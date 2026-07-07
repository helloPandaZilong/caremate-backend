package com.caremate.global.config;

import com.caremate.global.security.JwtAccessDeniedHandler;
import com.caremate.global.security.JwtAuthEntryPoint;
import com.caremate.global.security.JwtAuthFilter;
import jakarta.servlet.DispatcherType;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final JwtAuthEntryPoint entryPoint;
    private final JwtAccessDeniedHandler accessDeniedHandler;

    @Bean
    public PasswordEncoder passwordEncoder(){
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 공개범위
                .authorizeHttpRequests(auth -> auth
                        // SSE(SseEmitter) 및 비동기 처리의 AsyncContext.dispatch()는 초기 요청에서 이미 인가됨.
                        // AuthorizationFilter가 재진입 시 SecurityContext가 비어 익명으로 처리되는 것을 방지.
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                        // 전체 공개 (비회원 포함)
                        .requestMatchers("/api/actuator/health", "/api/actuator/prometheus").permitAll()
                        .requestMatchers("/api/auth/logout").authenticated()   // 로그아웃은 인증 필수
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/address/**").permitAll()   // 회원가입 주소 검색 프록시
                        .requestMatchers("/api/insurance-products", "/api/insurance-products/**").permitAll()
                        .requestMatchers("/api/repair-shops", "/api/repair-shops/**").permitAll()

                        // 역할별 공개
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        // /api/shop/** 중 정산·이미지·보고서는 ADMIN도 허용 (@PreAuthorize로 추가 검증),
                        // 나머지 자체 운영 API는 REPAIR_SHOP 전용 (@PreAuthorize에서 재확인)
                        .requestMatchers("/api/shop/**").hasAnyRole("REPAIR_SHOP", "ADMIN")
                        // 고객 자체 서비스 API — ADMIN은 /api/admin/** 전용 관리 API를 사용
                        .requestMatchers("/api/customer/**").hasRole("CUSTOMER")
                        .requestMatchers("/api/notifications/**").hasAnyRole("CUSTOMER", "REPAIR_SHOP", "ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration c = new CorsConfiguration();
        // 운영 배포시 실제 프론튼엔드 도메인 추가 필요 (FRONTEND_URL)
        String allowedOrigin = System.getenv("FRONTEND_URL");
        c.setAllowedOrigins(allowedOrigin != null
                ? List.of(allowedOrigin, "http://caremate.local")
                : List.of("http://localhost:3000", "http://caremate.local"));
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        c.setAllowedHeaders(List.of("*"));
        c.setAllowCredentials(true);   // refresh 쿠키 주고받기 위해 필수
        UrlBasedCorsConfigurationSource src = new UrlBasedCorsConfigurationSource();
        src.registerCorsConfiguration("/**", c);
        return src;
    }
}
