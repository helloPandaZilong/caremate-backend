package com.caremate.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * Google OAuth2 토큰 교환 및 사용자 정보 조회에 사용하는 RestClient 빈 설정.
 *
 * Spring Boot가 자동 구성하는 RestClient.Builder를 주입받아
 * 기본 설정(타임아웃, 메시지 컨버터 등)을 그대로 사용하는 싱글턴 RestClient를 생성한다.
 */
@Configuration
public class RestClientConfig {

//    /**
//     * @param builder Spring Boot 자동 구성 RestClient.Builder
//     * @return 외부 HTTP 호출에 사용할 싱글턴 RestClient
//     */
    @Bean
    public RestClient restClient() {
        return RestClient.builder().build();
    }
}
