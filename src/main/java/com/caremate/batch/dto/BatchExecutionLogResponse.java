package com.caremate.batch.dto;

import com.caremate.batch.entity.BatchExecutionLog;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class BatchExecutionLogResponse {

    private Long id;
    private String settlementMonth;
    private LocalDateTime executedAt;
    private int targetShopCount;
    private int successCount;
    private int failCount;
    private long totalAmount;
    private String status;           // SUCCESS / PARTIAL_FAIL / FAILED

    public static BatchExecutionLogResponse from(BatchExecutionLog log) {
        return BatchExecutionLogResponse.builder()
                .id(log.getId())
                .settlementMonth(log.getSettlementMonth())
                .executedAt(log.getExecutedAt())
                .targetShopCount(log.getTargetShopCount())
                .successCount(log.getSuccessCount())
                .failCount(log.getFailCount())
                .totalAmount(log.getTotalAmount())
                .status(log.getStatus())
                .build();
    }
}
