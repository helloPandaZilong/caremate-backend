package com.caremate.order.dto;

import com.caremate.order.entity.OrderImage;
import com.caremate.order.entity.RepairOrder;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class RepairOrderResponse {
    private Long id;
    private String orderNo;
    private Long repairShopId;
    private String shopName;
    private String damageDescription;
    private LocalDateTime reservedVisitAt;
    private String status;
    private String rejectedReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<String> beforeImages;

    public static RepairOrderResponse of(RepairOrder o, String shopName, List<OrderImage> images) {
        List<String> before = images == null ? List.of()
                : images.stream()
                .filter(i -> i.getImageType() == OrderImage.ImageType.BEFORE_REPAIR)
                .map(OrderImage::getImageKey)
                .toList();
        return RepairOrderResponse.builder()
                .id(o.getId())
                .orderNo(o.getOrderNo())
                .repairShopId(o.getRepairShopId())
                .shopName(shopName)
                .damageDescription(o.getDamageDescription())
                .reservedVisitAt(o.getReservedVisitAt())
                .status(o.getStatus().name())
                .rejectedReason(o.getRejectedReason())
                .createdAt(o.getCreatedAt())
                .updatedAt(o.getUpdatedAt())
                .beforeImages(before)
                .build();
    }
}
