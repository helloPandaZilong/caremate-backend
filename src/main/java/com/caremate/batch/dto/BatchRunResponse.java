package com.caremate.batch.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class BatchRunResponse {

    private String settlementMonth;  // 대상 연월
    private String status;           // SUCCESS / PARTIAL_FAIL / FAILED
    private String message;          // 결과 메시지
}
