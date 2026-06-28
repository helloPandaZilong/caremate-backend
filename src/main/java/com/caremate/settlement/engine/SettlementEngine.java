package com.caremate.settlement.engine;

/**
 * 정산 엔진 인터페이스 (5번 담당자 구현 예정)
 * 협업 인터페이스 합의 포인트 (추천안 v2.4):
 * - 6번 payments/confirm 트랜잭션 내에서 호출
 * - 5번이 실제 구현체 완성 전까지 SettlementEngineStub으로 연동
 */
public interface SettlementEngine {

    /**
     * 정산 엔진 실행
     * @param orderId repair_orders.id
     * @return SettlementResult (claimResults, totalExpectedRefundAmount, success)
     * @throws SettlementEngineException 엔진 실행 실패 시 → 전체 트랜잭션 롤백
     */
    SettlementResult execute(Long orderId);
}
