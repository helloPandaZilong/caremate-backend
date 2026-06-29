package com.caremate.auth.dto;

import com.caremate.member.entity.Member;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class LoginResponse {
    private String accessToken;
    private String tokenType;
    private Long expiredAt;
    private Long memberId;
    private String role;
    private String name;
    private String email; // 소셜 로그인 시 form.email을 알 수 없으므로 서버에서 반환

    public static LoginResponse of(String accessToken, long expiredAt, Member member) {
        return LoginResponse.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiredAt(expiredAt)
                .memberId(member.getId())
                .role(member.getRole().name())
                .name(member.getName())
                .email(member.getEmail())
                .build();
    }
}
