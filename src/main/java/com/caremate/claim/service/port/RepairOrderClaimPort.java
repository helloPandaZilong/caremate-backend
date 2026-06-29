package com.caremate.claim.service.port;

/**
 * 기능 C(청구하기(제출 패키지(zip) 다운로드))
 *
 * order/repair/payment 도메인과의 연동 포트.
 *
 * 청구 서비스가 repair_orders 상태를 전이시키고,
 * 패키지 생성에 필요한 리포트·영수증 데이터를 끌어오기 위한 계약.
 * 이 데이터들은 모두 다른 도메인 소유라 직접 의존하지 않고 포트로 받음.
 *
 * RepairOrder.status 는 OrderStatus enum(EnumType.STRING)이므로,
 * 구현체에서
 * order.getStatus().name() 으로 문자열을 넘기고,
 * 전이는 order 도메인의 상태 변경 메서드를 호출.
 */
public interface RepairOrderClaimPort {

    OrderClaimContext loadForClaim(Long repairOrderId, Long requesterId);

    /** 관리자 재시도용 — 소유자 검증 없이 컨텍스트 로드 */
    OrderClaimContext loadForRetry(Long repairOrderId);

    void markClaimRequested(Long repairOrderId);

    void markClaimCompleted(Long repairOrderId);

    Long findPaymentIdByOrder(Long repairOrderId);

    record OrderClaimContext(
            String currentStatus,
            String orderNo,
            String customerName,
            Long memberId,           // 알림 수신자 (고객 원클릭 시 requesterId, 재시도 시 주문 소유자)
            Long paymentId,
            int partsCost,
            int laborCost,
            int totalRepairCost,
            String troubleDescription,
            String pgReceiptUrl,
            int totalPaidAmount
    ) {}
}