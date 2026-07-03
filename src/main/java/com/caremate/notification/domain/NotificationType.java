package com.caremate.notification.domain;

/** 인앱 알람 타입 */
public enum NotificationType {

    // 접수 워크플로우
    ORDER_RECEIVED,
    ORDER_ACCEPTED,
    ORDER_REJECTED,
    REPAIR_STARTED,
    NO_SHOW_WARNING, // 노쇼 예정 경고
    NO_SHOW, // 실제 노쇼 처리 완료
    REPAIR_IMPOSSIBLE, // 수리 불가 판정
    REPORT_MODIFIED,   // 수리 리포트 수정 (REPAIR_DONE 이후) — 고객 재알림

    // 결제/정산
    PAYMENT_REQUESTED,
    PAYMENT_COMPLETED,
    ESTIMATED_CLAIM_NOTICE,

    // 청구
    CLAIM_REQUESTED, // 청구 요청 알람 - 수리점 수신
    CLAIM_DISPATCH_SUCCESS,
    CLAIM_DISPATCH_FAILED,

    // 월말 배치
    BATCH_COMPLETED,
    BATCH_FAILED,

    // 수리점 가입 심사
    SHOP_SIGNUP_REQUESTED, // 신규 수리점 가입 요청 - 관리자 수신
    REPAIR_SHOP_APPROVED,  // 관리자가 수리점 가입을 승인했을 때 수리점에 발송

    //수수료 청구
    FEE_CHARGE_REQUESTED,   // 관리자 수수료 청구 요청 - 수리점 수신
    FEE_PAYMENT_DUE_SOON,   // 납부 마감 하루 전 알림 - 수리점 수신
}
