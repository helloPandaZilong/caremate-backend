package com.caremate.order.entity;

import java.util.EnumSet;
import java.util.Set;

/**
 * repair_orders.status (9종) - 케어메이트_5조.md 14.1 기준
 *
 * RECEIVED → ACCEPTED → IN_REPAIR → REPAIR_DONE → PAYMENT_COMPLETED
 *    ↘ REJECTED      ↘ NO_SHOW   ↘ REPAIR_IMPOSSIBLE   → CLAIM_REQUESTED → CLAIM_COMPLETED
 *
 * 4번이 직접 전이시키는 구간: RECEIVED→ACCEPTED/REJECTED, ACCEPTED→IN_REPAIR/NO_SHOW,
 *                            IN_REPAIR→REPAIR_IMPOSSIBLE
 * 그 이후(REPAIR_DONE~CLAIM_COMPLETED)는 다른 담당자(2,5,6번) 영역이므로 이 모듈에서는
 * 읽기/표시 용도로만 사용한다.
 */
public enum OrderStatus {
    NONE,              // 초기 이력 기록용 sentinel (DB에 저장되지 않는 이전 상태)
    RECEIVED,
    ACCEPTED,
    REJECTED,
    NO_SHOW,
    IN_REPAIR,
    REPAIR_IMPOSSIBLE, // 수리 진행 중 수리 불가 판정 → 결제 흐름 없음
    REPAIR_DONE,
    PAYMENT_COMPLETED,
    CLAIM_REQUESTED,
    CLAIM_COMPLETED,
    RECEIPT_UPLOADED,
    CANCELED;

    /** 고객이 취소 가능한 상태: 수리점이 수락하기 전(RECEIVED)에만 가능. */
    public static final Set<OrderStatus> CUSTOMER_CANCELABLE = EnumSet.of(RECEIVED);

    /** "진행 중" — 보험 삭제 불가 조건(RECEIVED ~ CLAIM_REQUESTED). */
    public static final Set<OrderStatus> IN_PROGRESS = EnumSet.of(
            RECEIVED, ACCEPTED, IN_REPAIR, REPAIR_DONE, RECEIPT_UPLOADED, CLAIM_REQUESTED
    );
}
