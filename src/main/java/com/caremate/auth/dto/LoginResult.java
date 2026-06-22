package com.caremate.auth.dto;

import com.caremate.member.entity.Member;

public record LoginResult(String accessToken, String refreshToken, Member member) {
}
