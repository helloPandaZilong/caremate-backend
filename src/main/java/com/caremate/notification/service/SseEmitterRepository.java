package com.caremate.notification.service;

import com.caremate.notification.config.SseConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** memberId별 SseEmitter in-memory 저장소. 사용자별 FIFO 3개 cap. */
@Slf4j
@Repository
public class SseEmitterRepository {

    private final ConcurrentMap<Long, ArrayDeque<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public void add(Long memberId, SseEmitter emitter) {
        emitters.compute(memberId, (id, queue) -> {
            ArrayDeque<SseEmitter> q = queue == null ? new ArrayDeque<>() : queue;
            while (q.size() >= SseConfig.MAX_CONNECTIONS_PER_MEMBER) {
                SseEmitter removed = q.pollFirst();
                completeQuietly(removed);
                log.debug("[SSE] oldest emitter evicted memberId={}", memberId);
            }
            q.addLast(emitter);
            return q;
        });
    }

    public void remove(Long memberId, SseEmitter emitter) {
        emitters.computeIfPresent(memberId, (id, queue) -> {
            queue.remove(emitter);
            return queue.isEmpty() ? null : queue;
        });
    }

    public List<SseEmitter> findAllByMemberId(Long memberId) {
        ArrayDeque<SseEmitter> queue = emitters.get(memberId);
        return queue == null ? List.of() : new ArrayList<>(queue);
    }

    public Set<Long> memberIds() {
        return emitters.keySet();
    }

    public int totalConnectionCount() {
        return emitters.values().stream().mapToInt(ArrayDeque::size).sum();
    }

    private void completeQuietly(SseEmitter emitter) {
        if (emitter == null) return;
        try {
            emitter.complete();
        } catch (Exception ignored) {
        }
    }
}
