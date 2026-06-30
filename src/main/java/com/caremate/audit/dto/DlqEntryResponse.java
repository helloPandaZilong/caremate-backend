package com.caremate.audit.dto;

import com.caremate.audit.entity.DlqEntry;
import com.caremate.audit.entity.DlqStatus;

import java.time.LocalDateTime;

public record DlqEntryResponse(
        String dlqId,
        Long repairOrderId,
        String orderNo,
        Long requesterId,
        String insurerInfo,
        String errorCode,
        String errorMessage,
        String payloadSummary,
        int retryCount,
        DlqStatus status,
        LocalDateTime firstFailedAt,
        LocalDateTime lastFailedAt,
        LocalDateTime resolvedAt
) {
    public static DlqEntryResponse from(DlqEntry entry) {
        return new DlqEntryResponse(
                entry.getDlqId(),
                entry.getRepairOrderId(),
                entry.getOrderNo(),
                entry.getRequesterId(),
                entry.getInsurerInfo(),
                entry.getErrorCode(),
                entry.getErrorMessage(),
                entry.getPayloadSummary(),
                entry.getRetryCount(),
                entry.getStatus(),
                entry.getFirstFailedAt(),
                entry.getLastFailedAt(),
                entry.getResolvedAt()
        );
    }
}
