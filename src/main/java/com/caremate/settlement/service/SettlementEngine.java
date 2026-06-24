package com.caremate.settlement.service;

import com.caremate.settlement.entity.InsuranceClaim;

import java.util.List;

/**
 * 기능 1 — 결제 후 정산 엔진 트리거 + insurance_claims 산출 + expected_refund 반환.
 *
 * 정산 엔진 인터페이스.
 *
 * (payment)의 결제 승인 콜백 트랜잭션 안에서 호출.
 *
 * 금액(total_paid_amount)과 insurance_snapshot 은 엔진이 orderId/paymentId 로 직접 조회.
 * (SettlementInputPort).
 *
 * 호출 위치/트랜잭션: confirm @Transactional "안에서" 호출.
 * 구현체는 @Transactional 을 새로 열지 않고 호출자 트랜잭션에 참여.
 * → 하나라도 실패 시 전체 롤백.
 */
public interface SettlementEngine {

    /**
     * 정산 실행 (PAYMENT_COMPLETED 전이 시 1회).
     *
     * @param orderId   repair_orders.id (스냅샷 조회·로그용)
     * @param paymentId payments.id (금액 조회·청구 부모)
     * @return 산출·저장된 청구 목록 (claim_order 순)
     */
    List<InsuranceClaim> execute(Long orderId, Long paymentId);
}