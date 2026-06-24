package com.caremate.claim.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * 원클릭 청구 요청 응답
 * POST /api/customer/repair-orders/{orderId}/claim-request 의 data.
 */
@Getter
@Builder
public class ClaimRequestResponse {

    private final Long orderId;

    /** 최종 상태 (정상 시 CLAIM_COMPLETED) */
    private final String status;

    /** 생성된 패키지 S3 URL */
    private final String packageUrl;

    /** 보험사별 제출 안내 */
    private final List<ClaimSubmissionInfo> claims;

    @Getter
    @Builder
    public static class ClaimSubmissionInfo {
        private final Long claimId;
        private final String providerName;
        /** PACKAGE_READY */
        private final String status;
        /** 제출 사이트 URL 또는 채널명 (insurance_products.claim_channel_value) */
        private final String submissionLink;
        /** WEBSITE / KAKAO */
        private final String channelType;
    }
}