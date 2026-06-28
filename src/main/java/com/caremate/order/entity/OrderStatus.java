package com.caremate.order.entity;

import java.util.Set;

/**
 * 상태 9종 (ERD 14.1 참조).
 */
public final class OrderStatus {
    public static final String RECEIVED          = "RECEIVED";
    public static final String ACCEPTED          = "ACCEPTED";
    public static final String IN_REPAIR         = "IN_REPAIR";
    public static final String REPAIR_DONE       = "REPAIR_DONE";
    public static final String RECEIPT_UPLOADED  = "RECEIPT_UPLOADED";
    public static final String CLAIM_REQUESTED   = "CLAIM_REQUESTED";
    public static final String CLAIM_COMPLETED   = "CLAIM_COMPLETED";
    public static final String REJECTED          = "REJECTED";
    public static final String NO_SHOW              = "NO_SHOW";
    public static final String CANCELED             = "CANCELED";
    public static final String PAYMENT_COMPLETED    = "PAYMENT_COMPLETED";

    /** 고객이 취소 가능한 상태: 수리점이 수락하기 전(RECEIVED)에만 가능. */
    public static final Set<String> CUSTOMER_CANCELABLE = Set.of(RECEIVED);

    /** "진행 중" — 보험 삭제 불가 조건(RECEIVED ~ CLAIM_REQUESTED). */
    public static final Set<String> IN_PROGRESS = Set.of(
            RECEIVED, ACCEPTED, IN_REPAIR, REPAIR_DONE, RECEIPT_UPLOADED, CLAIM_REQUESTED
    );

    private OrderStatus() {}
}
