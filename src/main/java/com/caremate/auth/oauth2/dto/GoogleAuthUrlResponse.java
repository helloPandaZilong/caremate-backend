package com.caremate.auth.oauth2.dto;

/**
 * Google 인증 페이지 URL 생성 API 응답 DTO.
 *
 * 프론트엔드는 authorizationUrl로 사용자를 리다이렉트하고,
 * state 값을 sessionStorage에 저장해 콜백 시 CSRF 공격 여부를 검증한다.
 *
 * @param authorizationUrl 사용자를 리다이렉트할 Google OAuth2 인증 URL
 * @param state            CSRF 방지용 랜덤 UUID (프론트엔드가 sessionStorage에 저장해야 함)
 */
public record GoogleAuthUrlResponse(String authorizationUrl, String state) {}
