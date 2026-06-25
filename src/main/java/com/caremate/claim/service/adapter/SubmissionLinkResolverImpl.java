package com.caremate.claim.service.adapter;

import com.caremate.claim.service.port.SubmissionLinkResolver;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.insurance.entity.InsuranceProduct;
import com.caremate.insurance.entity.MemberInsurancePolicy;
import com.caremate.insurance.repository.InsuranceProductRepository;
import com.caremate.insurance.repository.MemberInsurancePolicyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 기능 B(결제 후 조회 - 보험사 제출 사이트 링크 조회)
 *
 * SubmissionLinkResolver 구현체.
 *
 * member_insurance_policy → insurance_product 를 타고 가서 제출 채널을 얻음.
 *
 * WEBSITE: claim_channel_value = 제출 사이트 URL
 * KAKAO: claim_channel_value = 카톡 챗봇 채널명 (카드사 — 추가 서류 분기 지점)
 *
 * insurance_products / member_insurance_policies 는 2번 소유. 현재는 가정 엔티티로 연동.
 */
@Component
@RequiredArgsConstructor
public class SubmissionLinkResolverImpl implements SubmissionLinkResolver {

    private final MemberInsurancePolicyRepository policyRepository;
    private final InsuranceProductRepository productRepository;

    @Override
    public SubmissionLinkResolver.SubmissionLink resolve(Long memberInsurancePolicyId) {
        MemberInsurancePolicy policy = policyRepository.findById(memberInsurancePolicyId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "보험 계약 없음: " + memberInsurancePolicyId));

        InsuranceProduct product = productRepository.findById(policy.getInsuranceProductId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "보험 상품 없음: " + policy.getInsuranceProductId()));

        return new SubmissionLink(
                product.getProviderName(),
                product.getClaimChannelType(),
                product.getClaimChannelValue()
        );
    }
}