package com.caremate.audit.dto;

import com.caremate.settlement.entity.SettlementEngineLog;

import java.time.LocalDateTime;

public record SettlementEngineLogResponse(
        Long id,
        Long repairOrderId,
        LocalDateTime executedAt,
        String inputSnapshot,
        String outputSnapshot,
        String status
) {
    public static SettlementEngineLogResponse from(SettlementEngineLog log) {
        return new SettlementEngineLogResponse(
                log.getId(),
                log.getRepairOrderId(),
                log.getExecutedAt(),
                log.getInputSnapshot(),
                log.getOutputSnapshot(),
                log.getStatus().name()
        );
    }
}
