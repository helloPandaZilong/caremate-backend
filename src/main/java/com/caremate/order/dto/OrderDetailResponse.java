package com.caremate.order.dto;

import java.time.LocalDateTime;
import java.util.List;

public record OrderDetailResponse(
        Long id,
        String orderNo,
        Long memberId,
        String customerName,
        String damageDescription,
        LocalDateTime reservedVisitAt,
        String status,
        String rejectedReason,
        List<String> beforeRepairImageUrls,
        List<String> afterRepairImageUrls,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
