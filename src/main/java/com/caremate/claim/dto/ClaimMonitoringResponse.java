package com.caremate.claim.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * GET /api/admin/claims/monitoring 응답 DTO.
 *
 * 청구 패키지 생성 현황 및 실패율.
 */
@Getter
@Builder
public class ClaimMonitoringResponse {

    /** 결제 완료 이후 전체 청구 대상 건수 (PAYMENT_COMPLETED + CLAIM_REQUESTED + CLAIM_COMPLETED) */
    private int totalClaimTargetCount;

    /** 패키지 생성 완료 건수 (CLAIM_COMPLETED) */
    private int completedCount;

    /** 패키지 생성 실패 건수 (CLAIM_REQUESTED 상태 + claim_package_logs 미존재) */
    private int failedCount;

    /** 청구 요청 전 대기 건수 (PAYMENT_COMPLETED — 아직 고객이 원클릭 요청 안 한 건) */
    private int pendingCount;

    /** 성공률 (%) — completedCount / (completedCount + failedCount) * 100, 대상 없으면 0 */
    private double successRate;

    /** 실패율 (%) — failedCount / (completedCount + failedCount) * 100, 대상 없으면 0 */
    private double failureRate;

    /** 실패 건 상세 목록 */
    private List<FailedClaimItem> failedItems;

    @Getter
    @Builder
    public static class FailedClaimItem {

        /** repair_orders.id */
        private Long orderId;

        /** repair_orders.order_no */
        private String orderNo;

        /** 고객 member_id */
        private Long memberId;

        /** 현재 상태 (CLAIM_REQUESTED 고정) */
        private String currentStatus;

        /** 접수 생성 일시 */
        private String createdAt;
    }
}
