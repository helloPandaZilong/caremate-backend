package com.caremate.batch.dto;

import java.util.List;

/** 관리자 수수료 청구 현황 페이징 응답 DTO. */
public record CommissionBillingPageResponse(
        List<CommissionBillingResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        long totalFeeAmount,
        int pendingCount
) {}
