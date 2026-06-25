package com.caremate.auth.oauth2.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Google UserInfo Endpoint (https://openidconnect.googleapis.com/v1/userinfo) 응답 매핑.
 *
 * OAuth2 액세스 토큰으로 Google에서 사용자 프로필 정보를 조회할 때 반환된다.
 * 필요한 필드만 정의하고, 나머지는 ignoreUnknown=true로 무시한다.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GoogleUserInfo(

    /**
     * Google 고유 사용자 식별자 (Subject).
     * 동일 사용자는 항상 같은 sub 값을 가지므로 소셜 계정 식별에 사용.
     */
    @JsonProperty("sub") String sub,

    /** Google 계정 이메일 주소 */
    @JsonProperty("email") String email,

    /** 이메일 인증 여부 — false이면 신뢰할 수 없는 계정 */
    @JsonProperty("email_verified") Boolean emailVerified,

    /** Google 프로필 표시 이름 */
    @JsonProperty("name") String name,

    /** Google 프로필 사진 URL (사용하지 않지만 향후 확장을 위해 포함) */
    @JsonProperty("picture") String picture
) {}
