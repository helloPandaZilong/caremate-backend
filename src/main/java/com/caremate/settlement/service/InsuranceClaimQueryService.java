package com.caremate.settlement.service;

import com.caremate.claim.dto.ClaimPackageResponse;
import com.caremate.claim.dto.SubmissionLinkResponse;
import com.caremate.claim.repository.ClaimPackageRepository;
import com.caremate.claim.service.SubmissionLinkResolver;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.settlement.dto.InsuranceClaimResponse;
import com.caremate.settlement.entity.InsuranceClaim;
import com.caremate.settlement.repository.InsuranceClaimRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 기능 B(결제 후 조회 - (예상 보험금 내역 · 패키지 · 제출 링크))
 *
 * 정산·청구 조회 전용 서비스 (읽기).
 *
 * 쓰기(청구 요청)는 ClaimPackageService 가 담당.
 *
 * 본인 소유 검증: claimId/orderId 가 요청자(requesterId) 것인지 확인이 필요하나,
 * payment·order 도메인과 엮여 MVP에서는 핵심 조회만 두고 소유 검증은 TODO 로 표시.
 * (실제로는 order.memberId == requesterId 를 RepairOrderClaimPort 등으로 확인할 것)
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InsuranceClaimQueryService {

    private final InsuranceClaimRepository claimRepository;
    private final ClaimPackageRepository claimPackageRepository;
    private final SubmissionLinkResolver submissionLinkResolver;

    /**
     * 결제 후 예상 보험금 내역 조회.
     * paymentId 기준 조회 메서드
     */
    public List<InsuranceClaimResponse> getClaimsByPayment(Long paymentId) {
        List<InsuranceClaim> claims = claimRepository.findByPaymentId(paymentId);
        return claims.stream().map(InsuranceClaimResponse::from).toList();
    }

    /** 보험 청구용 제출 패키지 조회/다운로드 (claimId → 그 청구가 속한 주문의 패키지) */
    public ClaimPackageResponse getPackage(Long repairOrderId) {
        return claimPackageRepository.findByRepairOrderId(repairOrderId)
                .map(ClaimPackageResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "패키지가 아직 생성되지 않았습니다."));
    }

    /** 보험사 제출 사이트 링크 조회 */
    public SubmissionLinkResponse getSubmissionLink(Long claimId) {
        InsuranceClaim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "청구 내역 없음: " + claimId));

        SubmissionLinkResolver.SubmissionLink link =
                submissionLinkResolver.resolve(claim.getMemberInsurancePolicyId());

        return SubmissionLinkResponse.builder()
                .claimId(claim.getId())
                .providerName(link.providerName())
                .channelType(link.channelType())
                .submissionLink(link.channelValue())
                .build();
    }
}