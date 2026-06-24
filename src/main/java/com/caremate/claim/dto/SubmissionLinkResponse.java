package com.caremate.claim.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 기능 B(결제 후 조회 - 보험사 제출 사이트 링크 조회)
 *
 * 보험사 제출 사이트 링크 응답.
 * GET /api/customer/insurance-claims/{claimId}/submission-link 에서 사용.
 */
@Getter
@Builder
public class SubmissionLinkResponse {

    private final Long claimId;
    private final String providerName;   // KT, 하나카드 등
    private final String channelType;    // WEBSITE / KAKAO
    private final String submissionLink; // URL 또는 채널명
}