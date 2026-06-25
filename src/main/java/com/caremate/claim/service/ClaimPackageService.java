package com.caremate.claim.service;

import com.caremate.claim.dto.ClaimRequestResponse;
import com.caremate.claim.entity.ClaimPackageLog;
import com.caremate.claim.repository.ClaimPackageRepository;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.settlement.entity.InsuranceClaim;
import com.caremate.settlement.repository.InsuranceClaimRepository;
import com.caremate.settlement.service.port.PolicyAccumulatorPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 청구 패키지 서비스
 *
 * 정산 서비스와 달리 이 트랜잭션은 독립적으로 시작된다(@Transactional).
 * 고객이 "원클릭 청구" 버튼을 눌렀을 때 컨트롤러가 직접 호출한다.
 *
 * 단계: 0)멱등 가드 → 1)CLAIM_REQUESTED → 2)패키지 생성 →
 * 3)PACKAGE_READY → 4)연간 누적 가산 → 5)CLAIM_COMPLETED+성공알림 → 6)실패 시 롤백+실패알림
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClaimPackageService {

    private final ClaimPackageRepository claimPackageRepository;
    private final InsuranceClaimRepository insuranceClaimRepository;
    private final ClaimPackageGenerator packageGenerator;
    private final PolicyAccumulatorPort policyAccumulatorPort;

    private final RepairOrderClaimPort repairOrderPort;
    private final ClaimNotificationPort notificationPort;
    private final SubmissionLinkResolver submissionLinkResolver;

    @Transactional
    public ClaimRequestResponse requestClaim(Long repairOrderId, Long requesterId) {

        // 0) 멱등 가드: 이미 패키지가 있으면 기존 결과 반환(중복 생성 금지)
        var existing = claimPackageRepository.findByRepairOrderId(repairOrderId);
        if (existing.isPresent()) {
            log.warn("청구 중복 요청: repairOrderId={} 기존 패키지 반환", repairOrderId);
            return buildResponse(repairOrderId, "CLAIM_COMPLETED", existing.get());
        }

        // 0-b) 현재 상태 PAYMENT_COMPLETED 검증
        RepairOrderClaimPort.OrderClaimContext ctx = repairOrderPort.loadForClaim(repairOrderId, requesterId);
        if (!"PAYMENT_COMPLETED".equals(ctx.currentStatus())) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "청구는 PAYMENT_COMPLETED 상태에서만 가능합니다. 현재=" + ctx.currentStatus());
        }

        try {
            // 1) status → CLAIM_REQUESTED
            repairOrderPort.markClaimRequested(repairOrderId);

            // 2) 패키지 생성 (리포트 + 영수증 → PDF/zip → S3)
            String packageUrl = packageGenerator.generateAndUpload(
                    new ClaimPackageGenerator.PackageInput(
                            repairOrderId,
                            ctx.orderNo(),
                            ctx.customerName(),
                            ctx.partsCost(),
                            ctx.laborCost(),
                            ctx.totalRepairCost(),
                            ctx.troubleDescription(),
                            ctx.pgReceiptUrl(),
                            ctx.totalPaidAmount()
                    ));
            ClaimPackageLog pkg = claimPackageRepository.save(
                    ClaimPackageLog.builder()
                            .repairOrderId(repairOrderId)
                            .packageUrl(packageUrl)
                            .build());

            // 3) insurance_claims.status → PACKAGE_READY (전 건)
            List<InsuranceClaim> claims = insuranceClaimRepository.findByPaymentId(ctx.paymentId());
            claims.forEach(InsuranceClaim::markPackageReady);
            insuranceClaimRepository.saveAll(claims);

            // 4) 연간 누적 가산 (CLAIM_COMPLETED 시점 — 기획서 9.5/11.7)
            for (InsuranceClaim c : claims) {
                policyAccumulatorPort.addAccumulation(c.getMemberInsurancePolicyId(), c.getExpectedAmount());
            }

            // 5) status → CLAIM_COMPLETED + 성공 알림
            repairOrderPort.markClaimCompleted(repairOrderId);
            notificationPort.notifyDispatchSuccess(requesterId, repairOrderId);

            log.info("청구 패키지 완료: repairOrderId={} claims={}건", repairOrderId, claims.size());
            return buildResponse(repairOrderId, "CLAIM_COMPLETED", pkg);

        } catch (BusinessException be) {
            // 실패 알림은 롤백과 무관하게 나가야 함(구현체에서 REQUIRES_NEW 권장)
            notificationPort.notifyDispatchFailed(requesterId, repairOrderId, be.getMessage());
            throw be;
        } catch (Exception e) {
            log.error("청구 패키지 생성 실패: repairOrderId={}", repairOrderId, e);
            notificationPort.notifyDispatchFailed(requesterId, repairOrderId, e.getMessage());
            throw new BusinessException(ErrorCode.PACKAGE_GENERATION_FAILED,
                    "청구 패키지 생성 실패: " + e.getMessage());
        }
    }

    private ClaimRequestResponse buildResponse(Long repairOrderId, String status, ClaimPackageLog pkg) {
        Long paymentId = repairOrderPort.findPaymentIdByOrder(repairOrderId);
        List<InsuranceClaim> claims = insuranceClaimRepository.findByPaymentId(paymentId);

        List<ClaimRequestResponse.ClaimSubmissionInfo> infos = claims.stream()
                .map(c -> {
                    SubmissionLinkResolver.SubmissionLink link =
                            submissionLinkResolver.resolve(c.getMemberInsurancePolicyId());
                    return ClaimRequestResponse.ClaimSubmissionInfo.builder()
                            .claimId(c.getId())
                            .providerName(link.providerName())
                            .status(c.getStatus().name())
                            .submissionLink(link.channelValue())
                            .channelType(link.channelType())
                            .build();
                })
                .toList();

        return ClaimRequestResponse.builder()
                .orderId(repairOrderId)
                .status(status)
                .packageUrl(pkg.getPackageUrl())
                .claims(infos)
                .build();
    }
}