package com.caremate.settlement.service;

import com.caremate.claim.dto.SubmissionLinkResponse;
import com.caremate.claim.service.port.SubmissionLinkResolver;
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
 * 기능 B(결제 후 조회 - (예상 보험금 내역 · 제출 링크))
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InsuranceClaimQueryService {

    private final InsuranceClaimRepository claimRepository;
    private final SubmissionLinkResolver submissionLinkResolver;

    /** 결제 후 예상 보험금 내역 조회 (paymentId 기준). */
    public List<InsuranceClaimResponse> getClaimsByPayment(Long paymentId) {
        List<InsuranceClaim> claims = claimRepository.findByPaymentId(paymentId);
        return claims.stream().map(InsuranceClaimResponse::from).toList();
    }

    /** 결제 후 보험사 제출 사이트 링크 조회 */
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