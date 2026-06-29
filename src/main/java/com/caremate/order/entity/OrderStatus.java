package com.caremate.order.entity;

import java.util.EnumSet;
import java.util.Set;

/**
 * repair_orders.status (ERD 14.1 기준)
 *
 * RECEIVED → ACCEPTED → IN_REPAIR → REPAIR_DONE → PAYMENT_COMPLETED
 *    ↘ REJECTED      ↘ NO_SHOW         → CLAIM_REQUESTED → CLAIM_COMPLETED
 */
public enum OrderStatus {
    NONE,              // 초기 이력 기록용 sentinel (DB에 저장되지 않는 이전 상태)
    RECEIVED,
    ACCEPTED,
    REJECTED,
    NO_SHOW,
    IN_REPAIR,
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
