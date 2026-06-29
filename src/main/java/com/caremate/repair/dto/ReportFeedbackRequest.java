package com.caremate.repair.dto;

import java.util.Map;

/**
 * AI 파싱 피드백 요청 DTO.
 *
 * @param orderId      수리 주문 ID
 * @param aiDraft      AI가 파싱한 원본 결과 (x) — AI를 사용하지 않은 경우 null
 * @param finalData    수리점이 최종 제출한 폼 값 (y)
 */
public record ReportFeedbackRequest(
        Long orderId,
        Map<String, Object> aiDraft,  // null 가능 (수동 작성 시)
        Map<String, Object> finalData
) {}
