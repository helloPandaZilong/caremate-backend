package com.caremate.batch.dto;

import com.caremate.batch.entity.MonthlySettlement;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class MonthlySettlementResponse {

    private Long settlementId;
    private String settlementMonth;              // 정산 연월 (예: 2026-06)
    private long totalPaymentAmount;             // 월 누적 매출 총액
    private int orderCount;                      // 월 결제 완료 건수
    private long totalExpectedRefundAmount;      // 월 고객 예상 환급 총합 (참고용)
    private LocalDateTime createdAt;             // 집계 생성 시각

    public static MonthlySettlementResponse from(MonthlySettlement settlement) {
        return MonthlySettlementResponse.builder()
                .settlementId(settlement.getId())
                .settlementMonth(settlement.getSettlementMonth())
                .totalPaymentAmount(settlement.getTotalPaymentAmount())
                .orderCount(settlement.getOrderCount())
                .totalExpectedRefundAmount(settlement.getTotalExpectedRefundAmount())
                .createdAt(settlement.getCreatedAt())
                .build();
    }
}
