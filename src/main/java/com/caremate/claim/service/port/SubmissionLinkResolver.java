package com.caremate.claim.service.port;

/**
 * 기능 B(결제 후 조회 - 보험사 제출 사이트 링크 조회)
 *
 * 보험사별 제출 사이트 링크 조회 포트.
 *
 * 제출 링크는 insurance_products.claim_channel_value(WEBSITE 일 때 URL)를 재사용.
 * member_insurance_policy → insurance_product 를 타고 가야 하므로 insurance 도메인에서 구현.
 * 별도 링크 컬럼을 추가하지 않음.
 */
public interface SubmissionLinkResolver {

    SubmissionLink resolve(Long memberInsurancePolicyId);

    record SubmissionLink(
            String providerName,
            String channelType,   // WEBSITE / KAKAO
            String channelValue   // URL 또는 채널명
    ) {}
}