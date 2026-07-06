package com.caremate.notification.service;

import com.caremate.global.response.PageResponse;
import com.caremate.notification.domain.Notification;
import com.caremate.notification.dto.NotificationReadAllResponse;
import com.caremate.notification.dto.NotificationReadResponse;
import com.caremate.notification.dto.NotificationResponse;
import com.caremate.notification.event.NotificationEvent;
import com.caremate.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** 알림 생성, 조회, 읽음 처리, SSE 발송 파이프라인. */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final int MAX_ATTEMPTS = 3;

    private final NotificationRepository notificationRepository;
    private final NotificationMessageTemplate messageTemplate;
    private final SseEmitterService sseEmitterService;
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

    /** 상태 변경 트랜잭션 커밋 후 호출되어야 한다. */
    public void dispatch(Notification notification) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            SseEmitterService.SendResult result = sseEmitterService.sendToMember(notification.getMemberId(), notification);

            if (result.successStatus()) {
                notificationLogService.success(notification, attempt);
                return;
            }
            if (result.noEmitterStatus()) {
                notificationLogService.noEmitter(notification);
                return;
            }

            if (attempt < MAX_ATTEMPTS) {
                notificationLogService.retry(notification, attempt, result.errorMessage());
            } else {
                notificationLogService.failed(notification, attempt, result.errorMessage());
                adminAlertService.createDispatchFailureAlert(notification, result.errorMessage());
            }
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> getNotifications(Long memberId, int page, int size) {
        Pageable pageable = PageRequest.of(normalizePage(page), normalizeSize(size), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<NotificationResponse> responsePage =
                notificationRepository.findByMemberIdOrderByCreatedAtDesc(memberId, pageable)
                        .map(NotificationResponse::from);

        return PageResponse.of(responsePage);

    }


    @Transactional
    public NotificationReadResponse markRead(Long memberId, Long notificationId) {
        Notification notification = notificationRepository.findByIdAndMemberId(notificationId, memberId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        notification.markRead();
        return new NotificationReadResponse(notification.getId(), notification.isRead());
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long memberId) {
        return notificationRepository.countByMemberIdAndReadFalse(memberId);
    }

    private int normalizePage(int page) {
        return Math.max(page, 0);
    }

    private int normalizeSize(int size) {
        if (size < 1) return 20;
        return Math.min(size, 100);
    }

    @Transactional
    public NotificationReadAllResponse markAllRead(Long memberId) {
        int markedCount = notificationRepository.markAllReadByMemberId(memberId);
        long unreadCount = notificationRepository.countByMemberIdAndReadFalse(memberId);
        return new NotificationReadAllResponse(markedCount, unreadCount);
    }
}
