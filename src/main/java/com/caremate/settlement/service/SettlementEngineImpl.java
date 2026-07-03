package com.caremate.settlement.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.insurance.repository.InsuranceProductRepository;
import com.caremate.insurance.repository.MemberInsurancePolicyRepository;
import com.caremate.notification.event.EstimatedClaimNoticeEvent;
import com.caremate.settlement.dto.CalculationResult;
import com.caremate.settlement.dto.InsuranceSnapshotItem;
import com.caremate.settlement.dto.SettlementResult;
import com.caremate.settlement.entity.InsuranceClaim;
import com.caremate.settlement.entity.SettlementEngineLog;
import com.caremate.settlement.repository.InsuranceClaimRepository;
import com.caremate.settlement.repository.SettlementEngineLogRepository;
import com.caremate.settlement.service.port.PolicyAccumulatorPort;
import com.caremate.settlement.service.port.SettlementInputPort;
import org.springframework.context.ApplicationEventPublisher;
import tools.jackson.core.type.TypeReference;
// Spring Boot 4.x → Jackson 3.x 사용, 패키지가 tools.jackson 으로 이동됨
// Jackson 3.x에서 JacksonException은 RuntimeException(unchecked)으로 변경됨
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 기능 A(결제 후 정산 엔진)
 *
 * 정산 엔진 구현체.
 *
 * 입력 조회 → 환급액 계산, 올해 누적 조회 → insurance_claims 저장 → 예상 환급액 합계 계산 -> 엔진 로그 기록
 *
 * SettlementEngine.execute(orderId, paymentId) 를 구현.
 * (payment)의 결제 승인 콜백 @Transactional "안에서" 호출되며,
 * 별도 트랜잭션을 열지 않음(호출자 트랜잭션 참여) → 하나라도 실패 시 전체 롤백.
 *
 *
 * SettlementInputPort: 입력(결제금액·스냅샷) 조회. (SettlementInput)
 *
 * SettlementCalculator: 환급액 계산.
 *
 * PolicyAccumulatorPort: 누적 한도 판정용 조회. (PolicyAccumulator)
 *
 * (연간 누적 "가산"은 여기서 하지 않음. — CLAIM_COMPLETED 시점에 청구 쪽에서 수행)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SettlementEngineImpl implements SettlementEngine {

    private final SettlementInputPort settlementInputPort;
    private final SettlementCalculator calculator;
    private final PolicyAccumulatorPort policyAccumulatorPort;

    private final InsuranceClaimRepository claimRepository;
    private final SettlementEngineLogRepository engineLogRepository;

    private final MemberInsurancePolicyRepository memberInsurancePolicyRepository;
    private final InsuranceProductRepository insuranceProductRepository;

    private final ObjectMapper objectMapper;

    private final ApplicationEventPublisher eventPublisher;

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    @Override
    public SettlementResult execute(Long orderId, Long paymentId) {

        // 0. 멱등 가드 - 이미 산출된 청구가 있으면 중복 실행하지 않고 기존 결과를 SettlementResult로 반환
        if (claimRepository.existsByPaymentId(paymentId)) {
            log.warn("정산 중복 실행 차단: paymentId={} 이미 청구 존재", paymentId);
            List<InsuranceClaim> existing = claimRepository.findByPaymentId(paymentId);
            return toSettlementResult(existing);
        }

        // 입력 조회: 결제금액(payment) + 스냅샷(order)
        SettlementInputPort.SettlementInput input = settlementInputPort.load(orderId, paymentId);
        int totalPaidAmount = input.totalPaidAmount();
        String insuranceSnapshotJson = input.insuranceSnapshotJson();

        // 정산 연월
        String claimMonth = LocalDate.now().format(MONTH_FMT);

        try {
            // 1) 스냅샷 파싱 (ACTIVE 전체가 아니라 동결된 스냅샷)
            List<InsuranceSnapshotItem> snapshot = parseSnapshot(insuranceSnapshotJson);

            // 2) 계산 (통신사 우선 → 카드사 잔여 순차 체인)
            List<CalculationResult> results = calculator.calculate(
                    snapshot,
                    totalPaidAmount,
                    policyId -> {
                        PolicyAccumulatorPort.Accumulator a = policyAccumulatorPort.getAccumulator(policyId);
                        return new SettlementCalculator.AnnualAccumulator(a.claimCount(), a.claimedAmount());
                    });

            // 3) insurance_claims 저장 (claim_order별 N건, status=CALCULATED)
            List<InsuranceClaim> claims = results.stream()
                    .map(r -> InsuranceClaim.builder()
                            .paymentId(paymentId)
                            .memberInsurancePolicyId(r.getPolicyId())
                            .claimOrder(r.getClaimOrder())
                            .baseAmount(r.getBaseAmount())
                            .expectedAmount(r.getExpectedAmount())
                            .claimMonth(claimMonth)
                            .build())
                    .toList();
            List<InsuranceClaim> saved = claimRepository.saveAll(claims);

            // 4) 예상 환급액 합계 계산 (Σ expected_amount)
            //    payments.expected_refund_amount 갱신은 (결제 confirm)이 담당.
            //    엔진은 SettlementResult로 합계를 반환만 함.
            int totalExpected = results.stream().mapToInt(CalculationResult::getExpectedAmount).sum();

            // 5) 성공 로그
            engineLogRepository.save(SettlementEngineLog.success(
                    orderId, insuranceSnapshotJson, toJson(results)));

            log.info("정산 완료: orderId={} 청구 {}건 예상환급합계={}", orderId, saved.size(), totalExpected);

            // 5-1) 산출 완료 알림 이벤트 발행 (고객 수신)
            //      입력에서 memberId·orderNo 를 가져와 수신자/표시 정보로 사용.
            List<EstimatedClaimNoticeEvent.ClaimAmount> claimAmounts = results.stream()
                    .map(r -> new EstimatedClaimNoticeEvent.ClaimAmount(
                            r.getProviderType(), resolveProviderName(r), r.getExpectedAmount()))
                    .toList();

            eventPublisher.publishEvent(new EstimatedClaimNoticeEvent(
                    input.memberId(),     // 수신자 (고객)
                    orderId,
                    input.orderNo(),
                    totalExpected,
                    claimAmounts));

            // 6) 반환용 SettlementResult 조립
            return toSettlementResult(saved);

        } catch (BusinessException be) {
            throw be;
        } catch (Exception e) {
            log.error("정산 실패: orderId={}", orderId, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "정산 엔진 실행 실패: " + e.getMessage());
        }
    }

    // 저장된 InsuranceClaim 목록을 반환용 SettlementResult 로 변환
    private SettlementResult toSettlementResult(List<InsuranceClaim> claims) {
        List<SettlementResult.ClaimResult> claimResults = claims.stream()
                .map(c -> SettlementResult.ClaimResult.builder()
                        .claimId(c.getId())
                        .claimOrder(c.getClaimOrder())
                        .expectedAmount(c.getExpectedAmount())
                        .status(c.getStatus().name())
                        .build())
                .toList();
        int total = claims.stream().mapToInt(InsuranceClaim::getExpectedAmount).sum();
        return SettlementResult.builder()
                .claimResults(claimResults)
                .totalExpectedRefundAmount(total)
                .success(true)
                .build();
    }

    private List<InsuranceSnapshotItem> parseSnapshot(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<List<InsuranceSnapshotItem>>() {});
        } catch (Exception e) {
            log.error("JSON 파싱 에러: {}", e.getMessage());
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "insurance_snapshot JSON 파싱 실패");
        }
    }

    private String toJson(Object o) {
        try {
            return objectMapper.writeValueAsString(o);
        } catch (Exception e) {
            return "{\"serializeError\":\"" + e.getMessage() + "\"}";
        }
    }

    private String resolveProviderName(CalculationResult result) {
        if (result.getProviderName() != null && !result.getProviderName().isBlank()) {
            return result.getProviderName();
        }

        return memberInsurancePolicyRepository.findById(result.getPolicyId())
                .flatMap(policy -> insuranceProductRepository.findById(policy.getInsuranceProductId()))
                .map(product -> {
                    if (product.getProviderName() != null && !product.getProviderName().isBlank()) {
                        return product.getProviderName();
                    }
                    return product.getProductName();
                })
                .orElse(result.getProviderType() != null ? result.getProviderType() : "보험");
    }
}