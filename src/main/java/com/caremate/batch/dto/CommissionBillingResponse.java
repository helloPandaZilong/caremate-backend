package com.caremate.batch.dto;

/** 관리자 수수료 청구 현황 응답 DTO. */
public record CommissionBillingResponse(
        Long settlementId,
        Long repairShopId,
        String shopName,
        String settlementMonth,
        long totalPaymentAmount,
        int orderCount,
        int feeRate,
        long feeAmount,
        String dueDate,
        String notifiedAt,
        String billingStatus
) {}
