package com.caremate.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * ⚠️ 통합 주의: 1번이 구축하는 global.config.SecurityConfig + JwtAuthenticationFilter로
 * 완전히 대체되어야 하는 임시 설정이다. 4번 모듈을 독립적으로 띄워 컨트롤러를
 * 테스트하기 위한 최소 골격만 둔다 (JWT 필터는 아직 없음).
 *
 * @PreAuthorize("hasRole('REPAIR_SHOP')") 가 동작하려면 1번이 만드는 인증 객체가
 * GrantedAuthority로 "ROLE_REPAIR_SHOP"을 부여해야 한다 — 1주차 합의 필요.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .anyRequest().authenticated()
                );
        // TODO: 1번의 JwtAuthenticationFilter를 UsernamePasswordAuthenticationFilter 앞에 추가
        return http.build();
    }
}
