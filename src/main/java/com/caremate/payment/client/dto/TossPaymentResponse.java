package com.caremate.payment.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 토스페이먼츠 결제 승인/취소 API 응답(Payment 객체) 중 본 프로젝트에서 사용하는 필드만 매핑한다.
 * 토스가 추가하는 카드/가상계좌 등 결제수단별 부가 필드는 ignoreUnknown=true로 무시한다.
 *
 * 참고: https://docs.tosspayments.com/reference
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentResponse(

    /** 결제 키값 — 결제 승인/취소/조회에 항상 사용되므로 DB에 영구 보관해야 한다 */
    @JsonProperty("paymentKey") String paymentKey,

    /** 우리 시스템이 생성한 주문번호(repair_orders.order_no)와 동일해야 한다 */
    @JsonProperty("orderId") String orderId,

    @JsonProperty("orderName") String orderName,

    /** 결제수단 (카드, 가상계좌, 간편결제 등) */
    @JsonProperty("method") String method,

    /** 결제 처리 상태: READY/IN_PROGRESS/WAITING_FOR_DEPOSIT/DONE/CANCELED/PARTIAL_CANCELED/ABORTED/EXPIRED */
    @JsonProperty("status") String status,

    /** 총 결제 금액 — 우리 쪽 요청 금액(amount)과 반드시 비교 검증해야 한다 */
    @JsonProperty("totalAmount") Integer totalAmount,

    /** 취소 가능 잔액 (전액 결제 시 totalAmount와 동일, 부분 취소 시 감소) */
    @JsonProperty("balanceAmount") Integer balanceAmount,

    @JsonProperty("approvedAt") String approvedAt,

    @JsonProperty("receipt") Receipt receipt
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Receipt(@JsonProperty("url") String url) {}
}
