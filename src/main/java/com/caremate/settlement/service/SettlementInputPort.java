package com.caremate.settlement.service;

/**
 * 기능 1 — 결제 후 정산 엔진 트리거 + insurance_claims 산출 + expected_refund 반환.
 *
 * 정산 엔진이 입력 데이터(결제금액 + 스냅샷)를 조회하는 포트.
 *
 * execute(orderId, paymentId)는 식별자만 받으므로,
 * 엔진이 내부에서 결제금액(payments.total_paid_amount)과 스냅샷(repair_orders.insurance_snapshot)을 끌어와야 함.
 *
 * - total_paid_amount 는 payment 도메인(6번) 소유 → PaymentRepository 로 조회
 * - insurance_snapshot 은 order 도메인(2번) 소유 → RepairOrderRepository 로 조회
 * 두 도메인에 직접 의존하지 않도록 포트로 묶었음. 구현체는 SettlementInputAdapter.
 */
public interface SettlementInputPort {

    // 정산 입력 묶음 조회
    SettlementInput load(Long orderId, Long paymentId);

    record SettlementInput(
            int totalPaidAmount,
            String insuranceSnapshotJson
    ) {}
}