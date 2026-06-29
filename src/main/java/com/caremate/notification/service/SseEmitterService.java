package com.caremate.notification.service;

import com.caremate.notification.config.SseConfig;
import com.caremate.notification.domain.Notification;
import com.caremate.notification.dto.SsePayload;
import com.caremate.notification.repository.NotificationRepository;
// Spring Boot 4.x → Jackson 3.x 사용, 패키지가 tools.jackson 으로 이동됨
// Jackson 3.x에서 JacksonException은 RuntimeException(unchecked)으로 변경됨
import tools.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ScheduledFuture;

/**
 * SSE 구독/송신 서비스.
 * MD 18.7: notification 이벤트, heartbeat 이벤트, Last-Event-ID 누락분 재전송.
 */
@Slf4j
@Service
public class SseEmitterService {

    private final SseEmitterRepository emitterRepository;
    private final NotificationRepository notificationRepository;
    private final JsonMapper jsonMapper;
    private final ThreadPoolTaskScheduler heartbeatScheduler;

    private ScheduledFuture<?> heartbeatTask;

    public SseEmitterService(SseEmitterRepository emitterRepository,
                             NotificationRepository notificationRepository,
                             JsonMapper jsonMapper,
                             @Qualifier("sseHeartbeatScheduler") ThreadPoolTaskScheduler heartbeatScheduler) {
        this.emitterRepository = emitterRepository;
        this.notificationRepository = notificationRepository;
        this.jsonMapper = jsonMapper;
        this.heartbeatScheduler = heartbeatScheduler;
    }

    @PostConstruct
    public void startHeartbeat() {
        heartbeatTask = heartbeatScheduler.scheduleAtFixedRate(
                this::broadcastHeartbeat,
                Instant.now().plusSeconds(15),
                Duration.ofMillis(SseConfig.HEARTBEAT_INTERVAL_MILLIS)
        );
    }

    @PreDestroy
    public void stopHeartbeat() {
        if (heartbeatTask != null) heartbeatTask.cancel(false);
    }

    public SseEmitter subscribe(Long memberId, Long lastEventId) {
        SseEmitter emitter = new SseEmitter(SseConfig.SSE_TIMEOUT_MILLIS);

        emitter.onCompletion(() -> emitterRepository.remove(memberId, emitter));
        emitter.onTimeout(() -> {
            emitterRepository.remove(memberId, emitter);
            emitter.complete();
        });
        emitter.onError(throwable -> emitterRepository.remove(memberId, emitter));

        emitterRepository.add(memberId, emitter);
        sendConnectedEvent(emitter);

        if (lastEventId != null && lastEventId > 0) {
            replayMissedNotifications(memberId, emitter, lastEventId);
        }

        return emitter;
    }

    public SendResult sendToMember(Long memberId, Notification notification) {
        List<SseEmitter> emitters = emitterRepository.findAllByMemberId(memberId);
        if (emitters.isEmpty()) {
            return SendResult.noEmitter();
        }

        String json = toJson(SsePayload.from(notification));
        boolean anySuccess = false;
        int failureCount = 0;

        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .id(String.valueOf(notification.getId()))
                        .name("notification")
                        .data(json)
                        .reconnectTime(SseConfig.RECONNECT_TIME_MILLIS));
                anySuccess = true;
            } catch (IOException | IllegalStateException e) {
                failureCount++;
                emitterRepository.remove(memberId, emitter);
                try {
                    emitter.completeWithError(e);
                } catch (Exception ignored) {
                }
            }
        }

        if (anySuccess) return SendResult.success();
        return SendResult.failed("All SSE emitter sends failed. failureCount=" + failureCount);
    }

    private void replayMissedNotifications(Long memberId, SseEmitter emitter, Long lastEventId) {
        List<Notification> missed = notificationRepository
                .findByMemberIdAndIdGreaterThanOrderByIdAsc(memberId, lastEventId);

        for (Notification notification : missed) {
            try {
                emitter.send(SseEmitter.event()
                        .id(String.valueOf(notification.getId()))
                        .name("notification")
                        .data(toJson(SsePayload.from(notification)))
                        .reconnectTime(SseConfig.RECONNECT_TIME_MILLIS));
            } catch (IOException | IllegalStateException e) {
                emitterRepository.remove(memberId, emitter);
                try {
                    emitter.completeWithError(e);
                } catch (Exception ignored) {
                }
                return;
            }
        }
    }

    private void broadcastHeartbeat() {
        if (emitterRepository.totalConnectionCount() == 0) return;

        for (Long memberId : emitterRepository.memberIds()) {
            for (SseEmitter emitter : emitterRepository.findAllByMemberId(memberId)) {
                try {
                    emitter.send(SseEmitter.event().name("heartbeat").data("{}"));
                } catch (IOException | IllegalStateException e) {
                    emitterRepository.remove(memberId, emitter);
                    try {
                        emitter.completeWithError(e);
                    } catch (Exception ignored) {
                    }
                }
            }
        }
    }

    private void sendConnectedEvent(SseEmitter emitter) {
        try {
            emitter.send(SseEmitter.event().name("connected").data("{}"));
        } catch (IOException | IllegalStateException e) {
            try {
                emitter.completeWithError(e);
            } catch (Exception ignored) {
            }
        }
    }

    private String toJson(SsePayload payload) {
        try {
            return jsonMapper.writeValueAsString(payload);
        } catch (Exception e) {
            // Jackson 3.x에서 JacksonException은 unchecked이므로 Exception으로 포괄 처리
            throw new IllegalStateException("SSE payload serialization failed", e);
        }
    }

    public record SendResult(Status status, String errorMessage) {
        public static SendResult success() { return new SendResult(Status.SUCCESS, null); }
        public static SendResult noEmitter() { return new SendResult(Status.NO_EMITTER, null); }
        public static SendResult failed(String errorMessage) { return new SendResult(Status.FAILED, errorMessage); }
        public boolean successStatus() { return status == Status.SUCCESS; }
        public boolean noEmitterStatus() { return status == Status.NO_EMITTER; }
    }

    public enum Status { SUCCESS, FAILED, NO_EMITTER }
}
