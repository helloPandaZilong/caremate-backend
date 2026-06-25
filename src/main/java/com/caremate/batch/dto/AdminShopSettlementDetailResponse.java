package com.caremate.batch.dto;

import com.caremate.batch.entity.MonthlySettlement;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class AdminShopSettlementDetailResponse {

    private Long settlementId;
    private Long repairShopId;
    private String settlementMonth;
    private long totalPaymentAmount;
    private int orderCount;
    private long totalExpectedRefundAmount;
    private LocalDateTime createdAt;

    public static AdminShopSettlementDetailResponse from(MonthlySettlement settlement) {
        return AdminShopSettlementDetailResponse.builder()
                .settlementId(settlement.getId())
                .repairShopId(settlement.getRepairShopId())
                .settlementMonth(settlement.getSettlementMonth())
                .totalPaymentAmount(settlement.getTotalPaymentAmount())
                .orderCount(settlement.getOrderCount())
                .totalExpectedRefundAmount(settlement.getTotalExpectedRefundAmount())
                .createdAt(settlement.getCreatedAt())
                .build();
    }
}
