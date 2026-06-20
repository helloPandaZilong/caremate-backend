package com.caremate.global.security;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

@Component
public class JwtTokenProvider {
    private final String secret;
    private final long accessValidity;
    private final long refreshValidity;
    private SecretKey key;

    public JwtTokenProvider(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.access-token-validity}") long accessValidity,
            @Value("${jwt.refresh-token-validity}") long refreshValidity) {
        this.secret = secret;
        this.accessValidity = accessValidity;
        this.refreshValidity = refreshValidity;
    }

    @PostConstruct
    void init() {
        // Base64 디코딩된 키가 32바이트 미만이면 여기서 예외 발생 → 시크릿을 늘리세요
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }

    public String createAccessToken(Long memberId, String role, String email) {
        return create(memberId, role, email, accessValidity);
    }

    public String createRefreshToken(Long memberId, String role, String email) {
        return create(memberId, role, email, refreshValidity);
    }

    private String create(Long memberId, String role, String email, long validity) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(memberId))   // sub = memberId
                .claim("role", role)                 // role = CUSTOMER/REPAIR_SHOP/ADMIN
                .claim("email", email)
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
}
