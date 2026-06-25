package com.caremate.batch.dto;

import com.caremate.batch.entity.MonthlySettlement;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AdminSettlementStatsResponse {

    private Long settlementId;
    private Long repairShopId;
    private String settlementMonth;
    private long totalPaymentAmount;
    private int orderCount;
    private long totalExpectedRefundAmount;

    public static AdminSettlementStatsResponse from(MonthlySettlement settlement) {
        return AdminSettlementStatsResponse.builder()
                .settlementId(settlement.getId())
                .repairShopId(settlement.getRepairShopId())
                .settlementMonth(settlement.getSettlementMonth())
                .totalPaymentAmount(settlement.getTotalPaymentAmount())
                .orderCount(settlement.getOrderCount())
                .totalExpectedRefundAmount(settlement.getTotalExpectedRefundAmount())
                .build();
    }
}
