package com.caremate.auth.oauth2.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Google Token Endpoint (https://oauth2.googleapis.com/token) 응답 매핑.
 *
 * 인가 코드(authorization code)를 액세스 토큰·ID 토큰으로 교환할 때 반환되는 응답이다.
 * Google이 추가하는 미지원 필드는 ignoreUnknown=true로 무시한다.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GoogleTokenResponse(

    /** Google API 호출에 사용하는 액세스 토큰 */
    @JsonProperty("access_token") String accessToken,

    /** JWT 형식의 ID 토큰 — 사용자 신원 정보가 클레임으로 담겨 있음 */
    @JsonProperty("id_token") String idToken,

    /** 액세스 토큰 만료까지 남은 초 */
    @JsonProperty("expires_in") Long expiresIn,

    /** 토큰 타입 (항상 "Bearer") */
    @JsonProperty("token_type") String tokenType,

    /** 부여된 스코프 목록 (공백 구분) */
    @JsonProperty("scope") String scope
) {}
