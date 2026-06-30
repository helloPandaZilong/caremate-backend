package com.caremate.audit.dto;

public record DlqRetryResultResponse(
        int total,
        int succeeded,
        int failed,
        String message
) {}
