package com.caremate.claim.service;

/**
 * order/repair/payment 도메인과의 연동 포트.
 *
 * <p>청구 서비스가 repair_orders 상태를 전이시키고, 패키지 생성에 필요한 리포트·영수증 데이터를
 * 끌어오기 위한 계약. 이 데이터들은 모두 다른 도메인 소유라 직접 의존하지 않고 포트로 받는다.</p>
 *
 * <p>RepairOrder.status 는 OrderStatus enum(EnumType.STRING)이므로, 구현체에서
 * order.getStatus().name() 으로 문자열을 넘기고, 전이는 order 도메인의 상태 변경 메서드를 호출한다.</p>
 */
public interface RepairOrderClaimPort {

    OrderClaimContext loadForClaim(Long repairOrderId, Long requesterId);

    void markClaimRequested(Long repairOrderId);

    void markClaimCompleted(Long repairOrderId);

    Long findPaymentIdByOrder(Long repairOrderId);

    record OrderClaimContext(
            String currentStatus,
            String orderNo,
            String customerName,
            Long paymentId,
            int partsCost,
            int laborCost,
            int totalRepairCost,
            String troubleDescription,
            String pgReceiptUrl,
            int totalPaidAmount
    ) {}
}