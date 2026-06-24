package com.caremate.notification.service;

import com.caremate.notification.domain.Notification;
import com.caremate.notification.domain.NotificationType;
import com.caremate.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** 발송 실패 3회 이후 관리자 장애 알림 생성. */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAlertService {

    private final AdminMemberProvider adminMemberProvider;
    private final NotificationRepository notificationRepository;

    public void createDispatchFailureAlert(Notification failedNotification, String reason) {
        var adminIds = adminMemberProvider.findActiveAdminMemberIds();
        if (adminIds.isEmpty()) {
            log.warn("No active admin receiver found for notification dispatch failure. notificationId={} reason={}",
                    failedNotification.getId(), reason);
            return;
        }

        String message = "알림 발송 실패가 3회 발생했습니다. notificationId=" + failedNotification.getId()
                + ", type=" + failedNotification.getType()
                + ", memberId=" + failedNotification.getMemberId()
                + ", reason=" + reason;

        for (Long adminId : adminIds) {
            notificationRepository.save(Notification.create(
                    adminId,
                    failedNotification.getRepairOrderId(),
                    NotificationType.CLAIM_DISPATCH_FAILED,
                    message
            ));
        }
    }
}
