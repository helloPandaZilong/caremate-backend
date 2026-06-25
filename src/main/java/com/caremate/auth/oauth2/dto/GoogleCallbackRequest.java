package com.caremate.auth.oauth2.dto;

/**
 * Google 인가 코드 콜백 API 요청 DTO.
 *
 * 프론트엔드 콜백 페이지(/auth/callback)에서 code를 추출한 후 백엔드로 전달한다.
 * redirectUri는 Google에 등록된 값과 정확히 일치해야 토큰 교환이 성공한다.
 *
 * @param code        Google이 발급한 일회용 인가 코드
 * @param redirectUri 백엔드에서 토큰 교환 시 Google에 전달할 리다이렉트 URI
 *                    (프론트엔드 콜백 페이지 URL — 예: http://localhost:3000/auth/callback)
 */
public record GoogleCallbackRequest(String code, String redirectUri) {}
