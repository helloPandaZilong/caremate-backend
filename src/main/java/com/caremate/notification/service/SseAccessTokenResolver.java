package com.caremate.notification.service;

/**
 * MD 18.7 query token 인증을 위한 포트.
 * 1번 인증 파트에서 JwtTokenProvider를 이용해 실제 구현체를 등록하면 된다.
 */
public interface SseAccessTokenResolver {

    Long resolveMemberId(String accessToken);
}
