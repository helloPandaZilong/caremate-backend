package com.caremate.notification.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

/** SSE 인프라 설정. MD 18.7: heartbeat 15초. */
@Configuration
public class SseConfig {

    public static final long SSE_TIMEOUT_MILLIS = 30L * 60L * 1000L;
    public static final long HEARTBEAT_INTERVAL_MILLIS = 15_000L;
    public static final int MAX_CONNECTIONS_PER_MEMBER = 3;
    public static final int RECONNECT_TIME_MILLIS = 3_000;

    @Bean(name = "sseHeartbeatScheduler")
    public ThreadPoolTaskScheduler sseHeartbeatScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(1);
        scheduler.setThreadNamePrefix("sse-heartbeat-");
        scheduler.setWaitForTasksToCompleteOnShutdown(true);
        scheduler.initialize();
        return scheduler;
    }
}
