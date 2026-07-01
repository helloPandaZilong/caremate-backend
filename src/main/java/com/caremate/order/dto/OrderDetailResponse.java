package com.caremate.order.dto;

import com.caremate.order.entity.OrderStatus;

import java.time.LocalDateTime;
import java.util.List;

public record OrderDetailResponse(
        Long id,
        String orderNo,
        Long memberId,
        String customerName,
        String damageDescription,
        LocalDateTime reservedVisitAt,
        OrderStatus status,
        String rejectedReason,
        List<String> customerImageUrls,       // 고객 접수 시 업로드한 사진
        List<String> beforeRepairImageUrls,   // 수리점 촬영 수리 전 사진
        List<String> afterRepairImageUrls,    // 수리점 촬영 수리 후 사진
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
