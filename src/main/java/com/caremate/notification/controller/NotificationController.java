package com.caremate.notification.controller;

import com.caremate.global.response.ApiResponse;
import com.caremate.global.response.PageResponse;
import com.caremate.notification.dto.NotificationReadAllResponse;
import com.caremate.notification.dto.NotificationReadResponse;
import com.caremate.notification.dto.NotificationResponse;
import com.caremate.notification.dto.UnreadCountResponse;
import com.caremate.notification.service.CurrentMemberProvider;
import com.caremate.notification.service.NotificationService;
import com.caremate.notification.service.SseAccessTokenResolver;
import com.caremate.notification.service.SseEmitterService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * MD 10.7, 18.7 알림 API.
 * - GET /api/notifications/subscribe?token={accessToken}
 * - GET /api/notifications
 * - PATCH /api/notifications/{id}/read
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final SseEmitterService sseEmitterService;
    private final SseAccessTokenResolver sseAccessTokenResolver;
    private final NotificationService notificationService;
    private final CurrentMemberProvider currentMemberProvider;

    @GetMapping(value = "/subscribe", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe(@RequestParam("token") String token,
                                @RequestHeader(value = "Last-Event-ID", required = false) String lastEventIdHeader) {
        Long memberId = sseAccessTokenResolver.resolveMemberId(token);
        Long lastEventId = parseLastEventId(lastEventIdHeader);
        return sseEmitterService.subscribe(memberId, lastEventId);
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<NotificationResponse>>> getNotifications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long memberId = currentMemberProvider.currentMemberId();
        return ResponseEntity.ok(ApiResponse.success(notificationService.getNotifications(memberId, page, size)));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<UnreadCountResponse>> getUnreadCount() {
        Long memberId = currentMemberProvider.currentMemberId();
        return ResponseEntity.ok(ApiResponse.success(new UnreadCountResponse(notificationService.getUnreadCount(memberId))));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<ApiResponse<NotificationReadAllResponse>> markAllRead() {
        Long memberId = currentMemberProvider.currentMemberId();
        return ResponseEntity.ok(ApiResponse.success(notificationService.markAllRead(memberId)));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<ApiResponse<NotificationReadResponse>> markRead(@PathVariable Long id) {
        Long memberId = currentMemberProvider.currentMemberId();
        return ResponseEntity.ok(ApiResponse.success(notificationService.markRead(memberId, id)));
    }

    private Long parseLastEventId(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
