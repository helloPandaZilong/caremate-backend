package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

import java.time.LocalDateTime;

/**
 * 노쇼 판정 알림.
 * 명세서 기준 수신 대상이 "고객·수리점" 양쪽이라, 같은 데이터로 record를 두 번
 * publish 한다(고객 1회, 수리점 계정 1회) — 수동 처리(ShopOrderService)와
 * 스케줄러 자동 처리(NoShowScheduler) 공용으로 사용한다.
 */
public record NoShowEvent(
        Long recipientMemberId,
        Long repairOrderId,
        String orderNo,
        String shopName,
        LocalDateTime reservedVisitAt
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.NO_SHOW;
    }
}
