package com.caremate.auth.service;

import com.caremate.global.security.JwtAuthFilter;
import com.caremate.global.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    private static final String RT_PREFIX = "refresh:";

    private final StringRedisTemplate redis;
    private final JwtTokenProvider jwtTokenProvider;

    public void saveRefreshToken(Long memberId, String refreshToken) {
        long ttl = jwtTokenProvider.getRemainingMillis(refreshToken);
        redis.opsForValue().set(RT_PREFIX + memberId, refreshToken, Duration.ofMillis(ttl));
    }

    // 토큰 재발급시 대조
    public String findRefreshToken(Long memberId) {
        return redis.opsForValue().get(RT_PREFIX + memberId);
    }

    // 로그아웃시
    public void removeRefreshToken(Long memberId) {
        redis.delete(RT_PREFIX + memberId);
    }

    // 로그아웃된 엑세스 토큰 블랙리스트에 등록
    public void blacklistAccessToken(String accessToken) {
        if (accessToken == null || accessToken.isBlank()) return;
        try {
            long ttl = jwtTokenProvider.getRemainingMillis(accessToken);
            if (ttl > 0) {
                redis.opsForValue().set(JwtAuthFilter.BLACKLIST_PREFIX + accessToken, "logout", Duration.ofMillis(ttl));
            }
            // ttl <= 0: 이미 만료된 토큰은 재사용 불가이므로 블랙리스트 불필요
        } catch (Exception e) {
            // ExpiredJwtException 등 — 이미 만료된 토큰은 블랙리스트 불필요, 로그아웃은 계속 진행
        }
    }
}
