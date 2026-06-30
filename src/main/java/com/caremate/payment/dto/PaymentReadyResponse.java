package com.caremate.payment.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 결제 준비 응답 — FE가 토스페이먼츠 SDK(requestPayment)를 호출할 때 그대로 사용한다.
 *
 * 토스 SDK 호출 예시(FE):
 *   tossPayments.requestPayment("카드", {
 *     amount, orderId: tossOrderId, orderName,
 *     customerKey, successUrl, failUrl
 *   })
 *
 * 주의: 토스 orderId는 한 번 사용(승인/취소 불문)되면 영구히 재사용 불가하므로
 * repair_orders.order_no를 그대로 쓰지 않고, 매 결제 시도(ready 호출)마다 고유한
 * tossOrderId를 새로 발급한다(같은 주문도 결제 실패 후 재시도 가능해야 하므로).
 */
@Getter
@Builder
public class PaymentReadyResponse {

    private Long orderId;        // 내부 주문 PK
    private String orderNo;      // 주문번호 (예: CM-20260618-0042) — 화면 표시용
    private String tossOrderId;  // 이번 결제 시도 전용 토스 orderId (orderNo + 고유 suffix) — SDK에 그대로 전달
    private String orderName;    // 토스 결제창에 표시될 주문명
    private String customerKey;  // 토스 SDK customerKey (회원별 고유값)
    private int amount;          // 결제 금액 (total_repair_cost)
}
