package com.caremate.claim.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * POST /api/admin/claims/packages/retry 응답 DTO.
 */
@Getter
@Builder
public class ClaimRetryResponse {

    /** 재시도 대상 건수 */
    private int totalRetryCount;

    /** 재시도 성공 건수 */
    private int successCount;

    /** 재시도 실패 건수 */
    private int failedCount;

    /** 건별 결과 */
    private List<RetryResultItem> results;

    @Getter
    @Builder
    public static class RetryResultItem {

        private Long orderId;
        private String orderNo;
        private boolean success;

        /** 실패 시 사유, 성공 시 null */
        private String failReason;
    }
}
