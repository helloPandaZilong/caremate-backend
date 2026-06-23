package com.caremate.notification.service;

import com.caremate.notification.domain.Notification;
import com.caremate.notification.event.NotificationEvent;
import com.caremate.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 알림 생성, 조회, 읽음 처리, SSE 발송 파이프라인. */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final int MAX_ATTEMPTS = 3;

    private final NotificationRepository notificationRepository;
    private final NotificationMessageTemplate messageTemplate;
    private final SseEmitterService sseEgit stash -umitterService;
    private final NotificationLogService notificationLogService;
    private final AdminAlertService adminAlertService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Notification create(NotificationEvent event) {
        String message = messageTemplate.render(event);

        return notificationRepository.save(Notification.create(
                event.recipientMemberId(),
                event.repairOrderId(),
                event.type(),
                message
        ));
    }

    public void dispatch(Notification notification) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                SseEmitterService.SendResult result =
                        sseEmitterService.sendToMember(notification.getMemberId(), notification);

                if (result.successStatus()) {
                    notificationLogService.success(notification, attempt);
                    log.info("SSE notification sent. notificationId={}, memberId={}, attempt={}",
                            notification.getId(), notification.getMemberId(), attempt);
                    return;
                }

                if (result.noEmitterStatus()) {
                    notificationLogService.noEmitter(notification);
                    log.info("No active SSE emitter. notificationId={}, memberId={}",
                            notification.getId(), notification.getMemberId());
                    return;
                }

                handleSendFailure(notification, attempt, result.errorMessage());

            } catch (Exception e) {
                handleSendFailure(notification, attempt, e.getMessage());
            }
        }
    }

    private void handleSendFailure(Notification notification, int attempt, String errorMessage) {
        if (attempt < MAX_ATTEMPTS) {
            notificationLogService.retry(notification, attempt, errorMessage);
            log.warn("SSE notification retry. notificationId={}, memberId={}, attempt={}, error={}",
                    notification.getId(), notification.getMemberId(), attempt, errorMessage);
            return;
        }

        notificationLogService.failed(notification, attempt, errorMessage);
        adminAlertService.createDispatchFailureAlert(notification, errorMessage);

        log.error("SSE notification failed after max attempts. notificationId={}, memberId={}, attempt={}, error={}",
                notification.getId(), notification.getMemberId(), attempt, errorMessage);
    }
}