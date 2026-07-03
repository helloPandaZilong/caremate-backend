package com.caremate.claim.service;

import com.caremate.audit.service.AuditService;
import com.caremate.claim.entity.ClaimPackageLog;
import com.caremate.claim.repository.ClaimPackageLogRepository;
import com.caremate.claim.service.port.RepairOrderClaimPort;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.notification.service.AdminMemberProvider;
import com.caremate.notification.event.ClaimDispatchFailedEvent;
import com.caremate.notification.event.ClaimDispatchSuccessEvent;
import com.caremate.notification.event.ClaimRequestedEvent;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.shop.entity.RepairShop;
import com.caremate.shop.repository.RepairShopRepository;
import com.caremate.settlement.entity.InsuranceClaim;
import com.caremate.settlement.repository.InsuranceClaimRepository;
import com.caremate.settlement.service.port.PolicyAccumulatorPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 기능 C(청구하기(제출 패키지(zip) 다운로드))
 *
 * 청구 패키지 서비스
 *
 * "보험 제출용 서류 청구하기" 버튼 한 번으로 처리.
 *
 * UI 화면 흐름:
 * 경고창(환불 불가 + 다운로드 안내) → 확인 → 이 서비스 호출 → zip 다운로드.
 *
 * 다운로드는 무한, 1회성 작업은 멱등 가드.
 * zip(PDF 2개)은 즉석 생성해 항상 반환 → 몇 번을 눌러도 다운로드 가능
 *
 * 상태 전이
 * 주문: PAYMENT_COMPLETED -> CLAIM_REQUESTED → CLAIM_COMPLETED
 * 보험청구: CALCULATED -> PACKAGE_READY
 *
 * 연간 누적 가산은
 * claim_packages_log 가 없을 때(=최초 1회)만 수행
 * 로그가 이미 있으면 위 1회성 작업은 건너뛰고 zip만 다시 만들어 반환
 *
 * S3·디스크 미사용. claim_packages_log 에는 URL이 아니라 생성 사실/일시만 남김.
 *
 * 단계:
 * 0) 1회성 작업 멱등 가드
 * 1) 상태전이: PAYMENT_COMPLETED → CLAIM_REQUESTED(환불 차단선)
 * 2) 패키지 생성
 * 3) 상태전이: CALCULATED → PACKAGE_READY
 * 4) 연간 누적 가산
 * 5) 상태 전이: CLAIM_REQUESTED -> CLAIM_COMPLETED + 로그 기록
 * 6) 성공 이벤트 publish (트랜잭션 커밋 직전)
 * 7) 실패 시 실패 이벤트 publish + 롤백
 */

@Slf4j
@Service
@RequiredArgsConstructor
public class ClaimPackageService {

    private final RepairOrderClaimPort repairOrderClaimPort;
    private final InsuranceClaimRepository insuranceClaimRepository;
    private final PolicyAccumulatorPort policyAccumulatorPort;

    private final ClaimPackageGenerator packageGenerator;
    private final ClaimPackageLogRepository packageLogRepository;

    private final ApplicationEventPublisher eventPublisher;
    private final AuditService auditService;

    private final RepairOrderRepository repairOrderRepository;
    private final RepairShopRepository repairShopRepository;

    private final AdminMemberProvider adminMemberProvider;

    /**
     * 청구하기(=패키지 다운로드).
     * @return 다운로드할 zip 바이트 (항상 반환)
     */
    @Transactional
    public byte[] requestClaimAndDownload(Long repairOrderId, Long requesterId) {

        // 주문건 컨텍스트 로드 (상태·금액·영수증 등)
        RepairOrderClaimPort.OrderClaimContext ctx =
                repairOrderClaimPort.loadForClaim(repairOrderId, requesterId);

        // 0) 최초 1회성 작업 멱등 가드 (상태 변경 및 누적) : 이미 처리되었으면 ZIP만 생성하고 종료
        if (packageLogRepository.existsByRepairOrderId(repairOrderId)) {
            log.info("[청구 중복 요청] 이미 청구된 주문 — 재다운로드만 진행 orderId={}", repairOrderId);
            return packageGenerator.generateZip(mapToInput(repairOrderId, ctx));
        }

        // 최초 1회만 실행되는 작업들
        try {
            // 상태 가드 — PAYMENT_COMPLETED 에서만 청구 시작 가능
            if (!"PAYMENT_COMPLETED".equals(ctx.currentStatus())) {
                throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                        "청구는 PAYMENT_COMPLETED 상태에서만 가능합니다. 현재=" + ctx.currentStatus());
            }

            // 1) 상태전이: PAYMENT_COMPLETED → CLAIM_REQUESTED
            repairOrderClaimPort.markClaimRequested(repairOrderId);

            RepairOrder order = repairOrderRepository.findById(repairOrderId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

            RepairShop shop = repairShopRepository.findById(order.getRepairShopId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

            eventPublisher.publishEvent(new ClaimRequestedEvent(
                    shop.getMemberId(),
                    order.getId(),
                    order.getOrderNo()
            ));

            // 2) 패키지 생성 (여기서 에러 나면 1번도 롤백)
            byte[] zip = packageGenerator.generateZip(mapToInput(repairOrderId, ctx));

            // 3) 상태전이: CALCULATED → PACKAGE_READY
            Long paymentId = ctx.paymentId();
            List<InsuranceClaim> claims = insuranceClaimRepository.findByPaymentId(paymentId);
            claims.forEach(InsuranceClaim::markPackageReady);

            // 4) 연간 누적 가산 (보험별 expected_amount)
            claims.forEach(c -> policyAccumulatorPort.addAccumulation(
                    c.getMemberInsurancePolicyId(), c.getExpectedAmount()));

            // 5) 상태 전이: CLAIM_REQUESTED -> CLAIM_COMPLETED + 로그 기록
            repairOrderClaimPort.markClaimCompleted(repairOrderId);
            packageLogRepository.save(ClaimPackageLog.create(repairOrderId));

            // 6) 감사 로그 기록 (REQUIRES_NEW — 별도 트랜잭션 커밋)
            auditService.recordSuccess(repairOrderId, ctx.orderNo(), requesterId, ctx.paymentId());

            // 7) 성공 이벤트 publish (트랜잭션 커밋 직전)
            // packageUrl 은 즉석 다운로드라 없음 → 빈 문자열(3번 템플릿에서 처리)
            eventPublisher.publishEvent(new ClaimDispatchSuccessEvent(
                    ctx.memberId(), repairOrderId, ctx.orderNo(), ""));

            log.info("[청구 패키지 생성 완료] 최초 처리 완료 orderId={}, 청구 {}건", repairOrderId, claims.size());
            return zip;

        } catch (Exception e) {
            // 8) 실패 감사 로그 기록 + DLQ 생성 (REQUIRES_NEW — 롤백과 무관하게 커밋)
            String errorCode = (e instanceof BusinessException be)
                    ? be.getErrorCode().getCode() : "INTERNAL_ERROR";
            auditService.recordFailure(repairOrderId, ctx.orderNo(), requesterId,
                    ctx.paymentId(), errorCode, e.getMessage());

            // 9) 실패 이벤트 publish + 롤백
            log.error("[청구 패키지 생성 실패] orderId={}", repairOrderId, e);
            eventPublisher.publishEvent(new ClaimDispatchFailedEvent(
                    ctx.memberId(), repairOrderId, ctx.orderNo(), e.getMessage()));
            adminMemberProvider.findActiveAdminMemberIds()
                    .forEach(adminId -> eventPublisher.publishEvent(
                            new ClaimDispatchFailedEvent(
                                    adminId,
                                    repairOrderId,
                                    ctx.orderNo(),
                                    e.getMessage()
                            )
                    ));
            throw new BusinessException(ErrorCode.PACKAGE_GENERATION_FAILED, "서류 생성 중 오류 발생"); // 트랜잭션 롤백 실행
        }
    }


    /**
     * 관리자 재시도 전용 메서드.
     * CLAIM_REQUESTED 상태에서 패키지 생성이 실패해 멈춰있는 건을 재처리한다.
     *
     * 기획서 11.5 규칙:
     *   - 재시도는 CLAIM_REQUESTED 상태에서만 동작
     *   - 이미 CLAIM_COMPLETED 면 멱등 무시 (정상 완료된 건)
     *   - 연간 누적 가산은 CLAIM_COMPLETED 최초 전이 1회만 (중복 가산 금지)
     *
     * 고객 requesterId 가 없으므로 알림은 주문 소유자(memberId)에게 발송한다.
     *
     * @return 성공 여부
     */
    @Transactional
    public boolean retryClaimPackage(Long repairOrderId) {

        // 이미 완료된 건이면 멱등 무시
        if (packageLogRepository.existsByRepairOrderId(repairOrderId)) {
            log.info("[재시도 멱등 무시] 이미 완료된 건 orderId={}", repairOrderId);
            return true;
        }

        // 컨텍스트 로드 (소유자 검증 없이 — 관리자 권한)
        RepairOrderClaimPort.OrderClaimContext ctx =
                repairOrderClaimPort.loadForRetry(repairOrderId);

        // 상태 가드 — CLAIM_REQUESTED 에서만 재시도 가능
        if (!"CLAIM_REQUESTED".equals(ctx.currentStatus())) {
            log.warn("[재시도 불가] 현재 상태={} orderId={}", ctx.currentStatus(), repairOrderId);
            return false;
        }

        try {
            // 1) 패키지 생성
            packageGenerator.generateZip(mapToInput(repairOrderId, ctx));

            // 2) 상태전이: CALCULATED → PACKAGE_READY
            Long paymentId = ctx.paymentId();
            List<InsuranceClaim> claims = insuranceClaimRepository.findByPaymentId(paymentId);
            claims.stream()
                    .filter(c -> c.getStatus() == InsuranceClaim.ClaimStatus.CALCULATED)
                    .forEach(InsuranceClaim::markPackageReady);

            // 3) 연간 누적 가산 — PACKAGE_READY 로 전이된 건만
            claims.stream()
                    .filter(c -> c.getStatus() == InsuranceClaim.ClaimStatus.PACKAGE_READY)
                    .forEach(c -> policyAccumulatorPort.addAccumulation(
                            c.getMemberInsurancePolicyId(), c.getExpectedAmount()));

            // 4) 상태 전이: CLAIM_REQUESTED → CLAIM_COMPLETED + 로그 기록
            repairOrderClaimPort.markClaimCompleted(repairOrderId);
            packageLogRepository.save(ClaimPackageLog.create(repairOrderId));

            // 5) 성공 알림 (주문 소유자에게)
            eventPublisher.publishEvent(new ClaimDispatchSuccessEvent(
                    ctx.memberId(), repairOrderId, ctx.orderNo(), ""));

            log.info("[재시도 성공] orderId={}", repairOrderId);
            return true;

        } catch (Exception e) {
            log.error("[재시도 실패] orderId={} error={}", repairOrderId, e.getMessage());
            eventPublisher.publishEvent(new ClaimDispatchFailedEvent(
                    ctx.memberId(), repairOrderId, ctx.orderNo(), e.getMessage()));
            adminMemberProvider.findActiveAdminMemberIds()
                    .forEach(adminId -> eventPublisher.publishEvent(
                            new ClaimDispatchFailedEvent(
                                    adminId,
                                    repairOrderId,
                                    ctx.orderNo(),
                                    e.getMessage()
                            )
                    ));
            throw e; // 호출자(ClaimRetryService)가 건별로 catch
        }
    }

    private ClaimPackageGenerator.PackageInput mapToInput(Long orderId, RepairOrderClaimPort.OrderClaimContext ctx) {
        return new ClaimPackageGenerator.PackageInput(
                orderId,
                ctx.orderNo(),
                ctx.reservedVisitAt(),      // 방문 일시
                ctx.customerName(),         // 실제 고객 이름
                ctx.customerPhone(),        // 고객 연락처
                ctx.shopName(),             // 수리점 상호
                ctx.businessNumber(),       // 사업자번호
                ctx.shopAddress(),          // 수리점 주소
                ctx.shopPhone(),            // 수리점 연락처
                ctx.partsCost(),
                ctx.laborCost(),
                ctx.totalRepairCost(),
                ctx.troubleDescription(),
                ctx.reportCreatedAt(),      // 수리 완료일
                ctx.repairRows(),           // 수리 항목 상세
                ctx.pgReceiptUrl(),
                ctx.totalPaidAmount(),
                ctx.paymentMethod(),        // 결제 수단
                ctx.paidAt()                // 결제 일시
        );
    }
}