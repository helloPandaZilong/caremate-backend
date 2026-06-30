package com.caremate.settlement.service.port;

/**
 * 기능 A(결제 후 정산 엔진 - 입력 조회(결제금액 + 스냅샷))
 *
 * 정산 엔진이 입력 데이터(결제금액 + 스냅샷)를 조회하는 포트.
 *
 * execute(orderId, paymentId)는 식별자만 받으므로,
 * 엔진이 내부에서 결제금액(payments.total_paid_amount)과 스냅샷(repair_orders.insurance_snapshot)을 끌어와야 함.
 *
 * 구현체는 SettlementInputAdapter.
 *
 * total_paid_amount: PaymentRepository 로 조회
 * insurance_snapshot: RepairOrderRepository 로 조회
 *
 */
public interface SettlementInputPort {

    // 정산 입력 묶음 조회
    SettlementInput load(Long orderId, Long paymentId);

    record SettlementInput(
            int totalPaidAmount,
            String insuranceSnapshotJson,
            Long memberId,    // 알림 수신자 (고객)
            String orderNo    // 알림 표시용 주문번호
    ) {}
}