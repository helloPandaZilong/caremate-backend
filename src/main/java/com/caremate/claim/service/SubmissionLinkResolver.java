package com.caremate.claim.service;

/**
 * 보험사별 제출 사이트 링크 조회 포트.
 *
 * 제출 링크는 insurance_products.claim_channel_value(WEBSITE 일 때 URL)를 재사용한다.
 * member_insurance_policy → insurance_product 를 타고 가야 하므로 insurance 도메인에서 구현한다.
 * 별도 링크 컬럼을 추가하지 않는다.
 */
public interface SubmissionLinkResolver {

    SubmissionLink resolve(Long memberInsurancePolicyId);

    record SubmissionLink(
            String providerName,
            String channelType,   // WEBSITE / KAKAO
            String channelValue   // URL 또는 채널명
    ) {}
}