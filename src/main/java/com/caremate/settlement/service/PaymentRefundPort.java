package com.caremate.settlement.service;

/**
 * 기능 1 — 결제 후 정산 엔진 트리거 + insurance_claims 산출 + expected_refund 반환.
 *
 * payments.expected_refund_amount 갱신 포트.
 *
 * payments 는 payment 도메인 소유.
 * 정산 도메인이 직접 PaymentRepository 를 의존하지 않도록 포트로 분리.
 * 구현체는 PaymentRefundAdapter 가 제공.
 */
public interface PaymentRefundPort {

    /**
     * 결제건의 총 예상 환급액을 갱신.
     * 호출자(SettlementService)와 동일 트랜잭션에서 실행되어야 함.
     */
    void updateExpectedRefund(Long paymentId, int expectedRefundAmount);
}