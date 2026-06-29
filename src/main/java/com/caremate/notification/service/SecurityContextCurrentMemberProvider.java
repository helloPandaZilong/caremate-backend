package com.caremate.notification.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Method;

/**
 * 1번 인증 파트 CustomUserDetails 구조가 달라도 최소 결합으로 memberId를 추출한다.
 * - principal.getMemberId()
 * - principal.getId()
 * - authentication.name 숫자
 */
@Component
@ConditionalOnMissingBean(CurrentMemberProvider.class)
public class SecurityContextCurrentMemberProvider implements CurrentMemberProvider {

    @Override
    public Long currentMemberId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }

        Object principal = authentication.getPrincipal();
        Long fromPrincipal = extractFromPrincipal(principal);
        if (fromPrincipal != null) return fromPrincipal;

        String name = authentication.getName();
        if (name != null && name.matches("\\d+")) {
            return Long.valueOf(name);
        }

        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                "Cannot resolve memberId from SecurityContext. Implement CurrentMemberProvider in auth module.");
    }

    private Long extractFromPrincipal(Object principal) {
        if (principal == null) return null;
        if (principal instanceof Long l) return l;
        if (principal instanceof Integer i) return i.longValue();
        if (principal instanceof String s && s.matches("\\d+")) return Long.valueOf(s);

        for (String methodName : new String[]{"getMemberId", "memberId", "getId", "id"}) {
            try {
                Method method = principal.getClass().getMethod(methodName);
                method.setAccessible(true);
                Object value = method.invoke(principal);
                if (value instanceof Number number) return number.longValue();
                if (value instanceof String s && s.matches("\\d+")) return Long.valueOf(s);
            } catch (Exception ignored) {
            }
        }
        return null;
    }
}