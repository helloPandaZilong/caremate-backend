package com.caremate.admin.dto;

import java.time.LocalDateTime;
import java.util.List;

public record DashboardResponse(
        MetricCards metrics,
        List<MonthlyRevenue> monthlyRevenue,
        List<MonthlyClaimPacket> monthlyClaimPackets,
        List<AnomalyItem> recentAnomalies
) {
    /** 4개 지표 카드 */
    public record MetricCards(
            long totalPlatformRevenue,
            long totalSettlementAmount,
            double settlementEngineSuccessRate,
            double claimPackageSuccessRate
    ) {}

    /**
     * 월별 수익 비교 막대 그래프 데이터 (최근 6개월).
     * platformRevenue: 월별 플랫폼 수익(= 정산 총액 × 고정 수수료율)
     * settlementTotal: 월별 수리점 전체 정산 총액(gross)
     */
    public record MonthlyRevenue(
            String month,          // YYYY-MM
            long platformRevenue,
            long settlementTotal
    ) {}

    /** 월별 보험 청구 패킷 꼭짓점 그래프 데이터 (최근 6개월) */
    public record MonthlyClaimPacket(
            String month,   // YYYY-MM
            long successCount,
            long failedCount
    ) {}

    /** 이상 징후 항목 */
    public record AnomalyItem(
            String type,
            String description,
            LocalDateTime occurredAt
    ) {}
}
