package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

/**

 *  이벤트는 구조화된 데이터만 담는다.
 *  다중 수신자는 같은 데이터로 record를 두 번 publish 한다.
 *  모든 record는 immutable해야 한다
 *
 */
public interface NotificationEvent {

    // 알림 수신자 memberId
    Long recipientMemberId();

    // 알림 분류
    NotificationType type();

    // 유관 주문 ID. 주문과 무관한 알림은 null
    Long repairOrderId();
}
