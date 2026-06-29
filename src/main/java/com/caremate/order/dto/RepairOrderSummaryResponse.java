package com.caremate.order.dto;

import com.caremate.order.entity.RepairOrder;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class RepairOrderSummaryResponse {
    private Long id;
    private String orderNo;
    private Long repairShopId;
    private String shopName;
    private LocalDateTime reservedVisitAt;
    private String status;
    private LocalDateTime createdAt;

    public static RepairOrderSummaryResponse of(RepairOrder o, String shopName) {
        return RepairOrderSummaryResponse.builder()
                .id(o.getId())
                .orderNo(o.getOrderNo())
                .repairShopId(o.getRepairShopId())
                .shopName(shopName)
                .reservedVisitAt(o.getReservedVisitAt())
                .status(o.getStatus().name())
                .createdAt(o.getCreatedAt())
                .build();
    }
}
