package com.caremate.admin.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 관리자 AI 정확도 현황 응답 DTO
 */
public record AiAccuracyStatsResponse(
        long totalCount,                          // 총 AI 파싱 횟수
        long noCorrectionCount,                   // 무보정(완전 정확) 건수
        double accuracyRate,                      // 정확도 % (무보정 / 전체 * 100)
        Map<String, Long> fieldCorrectionCounts,  // 필드별 보정 횟수
        Map<String, Double> fieldCorrectionRates, // 필드별 보정률 %
        List<RecentLog> recentLogs                // 최근 20건 로그
) {
    public record RecentLog(
            String id,
            Long orderId,
            List<String> correctedFields,
            LocalDateTime createdAt
    ) {}
}
