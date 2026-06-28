package com.caremate.notification.controller;



import com.caremate.notification.service.SseAccessTokenResolver;
import com.caremate.notification.service.SseEmitterService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final SseEmitterService sseEmitterService;
    private final SseAccessTokenResolver sseAccessTokenResolver;


    @GetMapping(value = "/subscribe", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe(@RequestParam("token") String token,
                                @RequestHeader(value = "Last-Event-ID", required = false) String lastEventIdHeader) {
        Long memberId = sseAccessTokenResolver.resolveMemberId(token);
        Long lastEventId = parseLastEventId(lastEventIdHeader);
        return sseEmitterService.subscribe(memberId, lastEventId);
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
