package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

/**
 * 수리점 가입 승인 알림 이벤트.
 *
 * AdminShopReviewService.approve() 호출 후 트랜잭션 커밋 시점에 발행됩니다.
 * NotificationEventListener가 NotificationEvent 타입으로 수신하여
 * notifications 테이블에 저장하고 SSE로 수리점 담당자에게 실시간 전송합니다.
 *
 * repairOrderId: 수리점 가입 심사는 주문과 무관하므로 null을 반환합니다.
 */
public record ShopApprovedNotificationEvent(
        Long shopMemberId   // 알림 수신자 = 승인된 수리점 회원 ID
) implements NotificationEvent {

    @Override
    public Long recipientMemberId() {
        return shopMemberId;
    }

    @Override
    public NotificationType type() {
        return NotificationType.REPAIR_SHOP_APPROVED;
    }

    @Override
    public Long repairOrderId() {
        // 수리점 심사는 수리 주문과 무관 → null 허용 (Notification.repairOrderId 컬럼은 nullable)
        return null;
    }
}
