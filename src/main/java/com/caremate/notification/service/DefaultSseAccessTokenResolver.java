package com.caremate.notification.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 로컬/통합 전 기본 구현체.
 * 실제 배포에서는 1번 파트 JwtTokenProvider 기반 구현체가 이 빈을 대체해야 한다.
 *
 * 지원:
 * 1) token 값이 숫자면 memberId로 간주(local smoke test용)
 * 2) JWT payload에 memberId/id/sub 숫자 claim이 있으면 추출
 *
 * 주의: 서명 검증은 하지 않으므로 운영용이 아니다.
 */
@Slf4j
@Component
@ConditionalOnMissingBean(SseAccessTokenResolver.class)
public class DefaultSseAccessTokenResolver implements SseAccessTokenResolver {

    private static final Pattern MEMBER_ID_PATTERN = Pattern.compile("\"(?:memberId|id|sub)\"\\s*:\\s*\"?(\\d+)\"?");

    @Override
    public Long resolveMemberId(String accessToken) {
        if (accessToken == null || accessToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "SSE token is required");
        }

        String token = accessToken.startsWith("Bearer ") ? accessToken.substring(7) : accessToken;
        if (token.matches("\\d+")) {
            return Long.valueOf(token);
        }

        String[] parts = token.split("\\.");
        if (parts.length >= 2) {
            try {
                String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
                Matcher matcher = MEMBER_ID_PATTERN.matcher(payload);
                if (matcher.find()) {
                    return Long.valueOf(matcher.group(1));
                }
            } catch (Exception e) {
                log.debug("SSE token payload parsing failed: {}", e.getMessage());
            }
        }

        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid SSE token");
    }
}
