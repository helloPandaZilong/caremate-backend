package com.caremate.notification.config;

// Spring Boot 4.x는 Jackson 3.x를 사용합니다.
// Jackson 3.x에서 패키지가 com.fasterxml.jackson → tools.jackson 으로 이동되었습니다.
// JwtAuthFilter, JwtAuthEntryPoint, JwtAccessDeniedHandler, SseEmitterService 모두 이 빈을 공유합니다.
import tools.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JacksonConfig {

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}