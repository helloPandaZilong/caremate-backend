package com.caremate.batch.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * GET /api/shop/settlements/{settlementMonth}/orders 응답 항목.
 *
 * 정산 집계(monthly_settlements)와 동일한 기준(payments.paidAt 의 연월)으로
 * 뽑은 건별 결제 내역이므로, 화면의 합계(총 매출·건수)와 항상 정합성이 맞는다.
 */
@Getter
@Builder
public class ShopSettlementOrderItemResponse {

    private Long orderId;
    private String orderNo;
    private String customerName;
    private int totalPaidAmount;
    private int expectedRefundAmount;
    private LocalDateTime paidAt;
}
