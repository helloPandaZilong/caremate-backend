package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

public record ShopSignupRequestedEvent(
        Long recipientMemberId,   // 관리자 memberId
        Long shopMemberId,
        String shopName,
        String businessNumber
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.SHOP_SIGNUP_REQUESTED;
    }

    @Override
    public Long repairOrderId() {
        return null;
    }
}