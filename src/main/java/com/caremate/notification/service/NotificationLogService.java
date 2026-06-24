package com.caremate.notification.service;

import com.caremate.notification.domain.Notification;
import com.caremate.notification.domain.NotificationLog;
import com.caremate.notification.repository.NotificationLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationLogService {

    private final NotificationLogRepository notificationLogRepository;

    public void success(Notification notification, int attempt) {
        save(notification, NotificationLog.Status.SUCCESS, attempt, null);
    }

    public void retry(Notification notification, int attempt, String errorMessage) {
        save(notification, NotificationLog.Status.RETRY, attempt, errorMessage);
    }

    public void failed(Notification notification, int attempt, String errorMessage) {
        save(notification, NotificationLog.Status.FAILED, attempt, errorMessage);
    }

    public void noEmitter(Notification notification) {
        save(notification, NotificationLog.Status.NO_EMITTER, 1, null);
    }

    private void save(Notification notification, NotificationLog.Status status, int attempt, String errorMessage) {
        notificationLogRepository.save(NotificationLog.builder()
                .notificationId(notification.getId())
                .memberId(notification.getMemberId())
//                .repairOrderId(notification.getRepairOrderId())
                .type(notification.getType().name())
                .channel(NotificationLog.Channel.SSE)
                .status(status)
                .attempt(attempt)
                .errorMessage(errorMessage)
                .build());
    }
}
