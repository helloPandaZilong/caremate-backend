package com.caremate.payment.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * GET /api/shop/payments 응답 항목 — 수리점 전체 결제 내역(월 제약 없음, 페이징).
 */
@Getter
@Builder
public class ShopPaymentHistoryItemResponse {

    private Long orderId;
    private String orderNo;
    private String customerName;
    private int totalPaidAmount;
    private int expectedRefundAmount;
    private String paymentMethod;
    private LocalDateTime paidAt;
}
