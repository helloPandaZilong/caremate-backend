package com.caremate.global.security;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * 1번이 구축하는 JwtAuthenticationFilter(global.security)가 인증 성공 시
 * SecurityContext의 Authentication#getName() 에 members.id(문자열)를 담는다는
 * 전제로 작성했다.
 *
 * ⚠️ 통합 주의: 1번과 실제 인증 객체 구조(principal 타입)를 1주차에 합의해야 한다.
 * CustomUserDetails 등 별도 객체를 쓴다면 getCurrentMemberId() 내부만 수정하면 된다.
 */
@Component
public class AuthUtil {

    public Long getCurrentMemberId() {
        String name = SecurityContextHolder.getContext().getAuthentication().getName();
        return Long.valueOf(name);
    }
}
