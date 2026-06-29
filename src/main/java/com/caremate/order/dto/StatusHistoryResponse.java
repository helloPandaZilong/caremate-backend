package com.caremate.order.dto;

import com.caremate.order.entity.OrderStatusHistory;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class StatusHistoryResponse {
    private String previousStatus;
    private String changedStatus;
    private Long changedBy;
    private String note;
    private LocalDateTime changedAt;

    public static StatusHistoryResponse from(OrderStatusHistory h) {
        return StatusHistoryResponse.builder()
                .previousStatus(h.getPreviousStatus().name())
                .changedStatus(h.getChangedStatus().name())
                .changedBy(h.getChangedBy())
                .note(h.getNote())
                .changedAt(h.getChangedAt())
                .build();
    }
}
