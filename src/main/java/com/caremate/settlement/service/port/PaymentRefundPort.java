package com.caremate.settlement.service.port;

/**
 * 기능 A(결제 후 정산 엔진 - payment 환급액 갱신)
 *
 * payments.expected_refund_amount 갱신 포트.
 *
 * 구현체는 PaymentRefundAdapter 가 제공.
 */
public interface PaymentRefundPort {

    /**
     * 결제건의 총 예상 환급액을 갱신.
     * 호출자(SettlementService)와 동일 트랜잭션에서 실행되어야 함.
     */
    void updateExpectedRefund(Long paymentId, int expectedRefundAmount);
}