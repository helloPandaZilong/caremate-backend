package com.caremate.global.security;

import com.caremate.notification.service.CurrentMemberProvider;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * CurrentMemberProvider 인터페이스의 JWT 인증 기반 구현체.
 *
 * JwtAuthFilter.doFilterInternal()에서 인증 성공 시 SecurityContext에 아래 형태로 저장합니다.
 *   new UsernamePasswordAuthenticationToken(
 *       memberId,          ← principal = Long 타입
 *       null,
 *       List.of(new SimpleGrantedAuthority("ROLE_" + role))
 *   )
 *
 * 따라서 principal을 Long으로 직접 캐스팅하여 memberId를 추출합니다.
 * 리플렉션을 사용하는 SecurityContextCurrentMemberProvider 폴백보다 타입 안전하고 성능이 우수합니다.
 *
 * 이 빈이 등록되면 notification 패키지의 SecurityContextCurrentMemberProvider는
 * @ConditionalOnMissingBean 조건에 의해 자동으로 비활성화됩니다.
 */
@Component
public class JwtCurrentMemberProvider implements CurrentMemberProvider {

    @Override
    public Long currentMemberId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        // 인증 정보가 없거나 익명 사용자인 경우
        if (auth == null || !auth.isAuthenticated()
                || "anonymousUser".equals(auth.getPrincipal())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "인증이 필요합니다.");
        }

        Object principal = auth.getPrincipal();

        // JwtAuthFilter가 설정하는 정상 경로: principal = Long(memberId)
        if (principal instanceof Long memberId) {
            return memberId;
        }

        // 안전 장치: principal이 문자열인 경우 (구현 변경 등 예외 상황 대비)
        try {
            return Long.valueOf(auth.getName());
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "SecurityContext에서 memberId를 추출할 수 없습니다. " +
                    "principal 타입: " + (principal != null ? principal.getClass().getSimpleName() : "null")
            );
        }
    }
}
