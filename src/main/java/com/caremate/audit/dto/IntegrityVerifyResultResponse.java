package com.caremate.audit.dto;

public record IntegrityVerifyResultResponse(
        int total,
        int verified,
        int tampered,
        int failed,
        String message
) {}
