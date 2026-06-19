package com.caremate.order.entity;

/**
 * repair_orders.status (9종) - 케어메이트_5조.md 14.1 기준
 *
 * RECEIVED → ACCEPTED → IN_REPAIR → REPAIR_DONE → PAYMENT_COMPLETED
 *    ↘ REJECTED      ↘ NO_SHOW         → CLAIM_REQUESTED → CLAIM_COMPLETED
 *
 * 4번이 직접 전이시키는 구간: RECEIVED→ACCEPTED/REJECTED, ACCEPTED→IN_REPAIR/NO_SHOW
 * 그 이후(REPAIR_DONE~CLAIM_COMPLETED)는 다른 담당자(2,5,6번) 영역이므로 이 모듈에서는
 * 읽기/표시 용도로만 사용한다.
 */
public enum OrderStatus {
    RECEIVED,
    ACCEPTED,
    REJECTED,
    NO_SHOW,
    IN_REPAIR,
    REPAIR_DONE,
    PAYMENT_COMPLETED,
    CLAIM_REQUESTED,
    CLAIM_COMPLETED
}
