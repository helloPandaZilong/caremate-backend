package com.caremate.notification.listener;

import com.caremate.notification.domain.Notification;
import com.caremate.notification.event.NotificationEvent;
import com.caremate.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** MD 11.8, 18.7: 상태 변경 트랜잭션 커밋 이후 알림 발송. */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationService notificationService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handle(NotificationEvent event) {
        Notification notification = notificationService.create(event);
        notificationService.dispatch(notification);
    }
}
