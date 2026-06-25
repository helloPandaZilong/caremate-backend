package com.caremate.global.security;

import com.caremate.notification.service.CurrentMemberProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * SecurityContext에서 현재 로그인한 회원 ID를 반환하는 유틸리티 컴포넌트.
 *
 * CurrentMemberProvider(= JwtCurrentMemberProvider)에 위임하여 JWT 인증 구현과 분리합니다.
 * 인증 구현이 변경되더라도 이 클래스는 수정할 필요가 없습니다.
 *
 * 사용처:
 *   - ShopDashboardService
 *   - ShopProfileService
 *   - ShopOrderService
 * 세 서비스는 이 클래스를 그대로 사용하므로 코드 변경이 필요 없습니다.
 */
@Component
@RequiredArgsConstructor
public class AuthUtil {

    private final CurrentMemberProvider currentMemberProvider;

    /**
     * 현재 인증된 사용자의 memberId를 반환합니다.
     * 인증되지 않은 상태에서 호출하면 ResponseStatusException(401)이 발생합니다.
     */
    public Long getCurrentMemberId() {
        return currentMemberProvider.currentMemberId();
    }
}
