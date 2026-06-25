package com.caremate.global.security;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.notification.service.SseAccessTokenResolver;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKey;
import java.util.Date;

// SseAccessTokenResolver 인터페이스를 구현하여 SSE 구독 엔드포인트의 토큰 인증을 담당합니다.
// @ConditionalOnMissingBean 조건으로 DefaultSseAccessTokenResolver는 이 빈이 등록되면 비활성화됩니다.
@Component
public class JwtTokenProvider implements SseAccessTokenResolver {
    private final String secret;
    private final long accessExpiration;
    private final long refreshExpiration;
    private SecretKey key;

    public JwtTokenProvider(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.access-expiration}") long accessExpiration,
            @Value("${jwt.refresh-expiration}") long refreshExpiration) {
        this.secret = secret;
        this.accessExpiration = accessExpiration;
        this.refreshExpiration = refreshExpiration;
    }

    @PostConstruct
    void init() {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }

    public String createAccessToken(Long memberId, String role, String email) {
        return create(memberId, role, email, accessExpiration);
    }

    public String createRefreshToken(Long memberId, String role, String email) {
        return create(memberId, role, email, refreshExpiration);
    }

    private String create(Long memberId, String role, String email, long validity) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(memberId))   // sub = memberId
                .claim("role", role) // role = CUSTOMER/REPAIR_SHOP/ADMIN
                .claim("email", email) // email 정보 포함
                .issuedAt(now)
                .expiration(new Date(now.getTime() + validity))
                .signWith(key)
                .compact();
    }

    public Long getMemberId(String token) {
        return Long.valueOf(parse(token).getPayload().getSubject());
    }

    public String getRole(String token) {
        return parse(token).getPayload().get("role", String.class);
    }

    public String getEmail(String token) {
        return parse(token).getPayload().get("email", String.class);
    }

    /** 만료=TOKEN_EXPIRED, 위조/형식오류=UNAUTHORIZED 로 구분해서 던짐 */
    public void validate(String token) {
        try {
            parse(token);
        } catch (ExpiredJwtException e) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
    }

    /** Redis 블랙리스트/리프레시 TTL을 토큰 잔여시간에 맞추기 위해 사용 */
    public long getRemainingMillis(String token) {
        return parse(token).getPayload().getExpiration().getTime() - System.currentTimeMillis();
    }

    private Jws<Claims> parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
    }

    /**
     * SSE 구독 시 쿼리 파라미터로 전달된 액세스 토큰에서 memberId를 추출합니다.
     *
     * EventSource는 HTTP 헤더를 설정할 수 없어 토큰을 URL 쿼리 파라미터로 전달합니다.
     * (JwtAuthFilter에서 ?token= 쿼리를 허용하는 이유와 동일)
     *
     * 처리 순서:
     * 1. "Bearer " 접두어 제거 (프론트에서 붙여서 보내는 경우 대비)
     * 2. validate() — 서명 검증 + 만료 검사 (실패 시 BusinessException)
     * 3. getMemberId() — JWT sub 클레임에서 memberId 추출
     * 4. BusinessException → ResponseStatusException(401) 변환
     *    (SSE 컨트롤러는 일반 필터 예외 처리 흐름 밖에 있어 직접 변환 필요)
     */
    @Override
    public Long resolveMemberId(String accessToken) {
        if (accessToken == null || accessToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "SSE token is required");
        }
        // "Bearer " 접두어가 있으면 제거
        String token = accessToken.startsWith("Bearer ")
                ? accessToken.substring(7)
                : accessToken;
        try {
            validate(token);        // 서명 검증 + 만료 검사
            return getMemberId(token); // sub 클레임 → memberId
        } catch (BusinessException e) {
            // TOKEN_EXPIRED, UNAUTHORIZED → 401로 변환
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Invalid or expired SSE token: " + e.getErrorCode().getMessage());
        }
    }
}
