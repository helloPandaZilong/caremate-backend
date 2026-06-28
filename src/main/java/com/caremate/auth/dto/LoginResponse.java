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

    public static LoginResponse of(String accessToken, long expiredAt, Member member) {
        return LoginResponse.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiredAt(expiredAt)
                .memberId(member.getId())
                .role(member.getRole().name())
                .name(member.getName())
                .build();
    }
}
