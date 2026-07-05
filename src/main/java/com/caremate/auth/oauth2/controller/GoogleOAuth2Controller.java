package com.caremate.auth.oauth2.controller;

import com.caremate.auth.dto.LoginResponse;
import com.caremate.auth.dto.LoginResult;
import com.caremate.auth.oauth2.dto.GoogleAuthUrlResponse;
import com.caremate.auth.oauth2.dto.GoogleCallbackRequest;
import com.caremate.auth.oauth2.dto.GoogleTokenResponse;
import com.caremate.auth.oauth2.dto.GoogleUserInfo;
import com.caremate.auth.oauth2.service.GoogleOAuth2Service;
import com.caremate.auth.service.AuthService;
import com.caremate.global.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

/**
 * Google OAuth2 Authorization Code Flow REST API.
 *
 * ┌──────────────────────────────────────────────────────────────────────────┐
 * │  엔드포인트 흐름                                                           │
 * │                                                                            │
 * │  [1] GET  /api/auth/oauth2/google/authorize?redirectUri=<callback-url>     │
 * │       → Google 인증 URL + CSRF state 반환                                  │
 * │       → 프론트엔드가 해당 URL로 브라우저를 리다이렉트                         │
 * │                                                                            │
 * │  [2] POST /api/auth/oauth2/google/callback                                 │
 * │       { code, redirectUri }                                                 │
 * │       → 인가 코드를 Google 액세스 토큰으로 교환                              │
 * │       → 사용자 정보 조회 → 회원 조회/생성 → JWT 발급                         │
 * │       → 일반 로그인과 동일한 LoginResponse 반환                              │
 * └──────────────────────────────────────────────────────────────────────────┘
 *
 * 두 엔드포인트 모두 /api/auth/** 에 포함되어 SecurityConfig에서 permitAll 처리됨.
 */
@RestController
@RequestMapping("/api/auth/oauth2/google")
@RequiredArgsConstructor
public class GoogleOAuth2Controller {

    private final GoogleOAuth2Service googleOAuth2Service;
    private final AuthService authService;

    // jwt.refresh-expiration(ms)과 항상 일치시키기 위해 쿠키 만료값을 설정에서 계산한다 (하드코딩 금지)
    @Value("${jwt.refresh-expiration}")
    private long refreshExpirationMillis;

    /**
     * [Step 1] Google OAuth2 인증 페이지 URL 생성.
     *
     * 프론트엔드에서 Google 로그인 버튼 클릭 시 이 API를 호출한다.
     * 반환된 authorizationUrl로 브라우저를 리다이렉트하고,
     * state 값은 sessionStorage에 저장해 콜백 시 CSRF 검증에 사용한다.
     *
     * @param redirectUri Google 인증 완료 후 리다이렉트될 프론트엔드 콜백 URL
     *                    (예: http://localhost:3000/auth/callback)
     */
    @GetMapping("/authorize")
    public ResponseEntity<ApiResponse<GoogleAuthUrlResponse>> authorize(
            @RequestParam String redirectUri) {

        GoogleAuthUrlResponse response = googleOAuth2Service.buildAuthorizationUrl(redirectUri);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * [Step 2] Google 인가 코드 → JWT 교환 (로그인 완료).
     *
     * 프론트엔드 콜백 페이지(/auth/callback)가 URL 파라미터에서 code를 추출해
     * 이 API를 호출한다. 반환된 accessToken과 refreshToken(HttpOnly 쿠키)을
     * 이용해 일반 로그인과 동일하게 인증 상태를 유지한다.
     *
     * @param req  { code: 인가코드, redirectUri: 콜백URL }
     * @param resp HttpServletResponse — refreshToken 쿠키 설정에 사용
     */
    @PostMapping("/callback")
    public ResponseEntity<ApiResponse<LoginResponse>> callback(
            @RequestBody GoogleCallbackRequest req,
            HttpServletResponse resp,
            HttpServletRequest httpRequest) {

        // CSRF 방지용 state 서버 측 검증 — authorize 단계에서 Redis에 저장한 값과 대조 후 1회 소비
        // 프론트를 거치지 않고 이 API를 직접 호출하는 login CSRF 경로를 여기서 차단한다.
        googleOAuth2Service.validateAndConsumeState(req.state());

        // 인가 코드 → Google 액세스 토큰 교환
        GoogleTokenResponse tokens = googleOAuth2Service.exchangeCode(req.code(), req.redirectUri());

        // Google 액세스 토큰 → 사용자 정보 조회 (email, name, sub)
        GoogleUserInfo userInfo = googleOAuth2Service.getUserInfo(tokens.accessToken());

        // 사용자 정보 기반 회원 조회/생성 → JWT 발급
        LoginResult result = googleOAuth2Service.loginOrSignup(userInfo);

        // Google 로그인 성공 시 접속 이력 기록 (AuthService 메서드 재사용, 항상 성공)
        authService.saveLoginHistory(result.member(), result.member().getEmail(), true, httpRequest);

        return ResponseEntity.ok()
                // refreshToken은 일반 로그인과 동일하게 HttpOnly 쿠키로 전달
                .header(HttpHeaders.SET_COOKIE, refreshCookie(result.refreshToken()).toString())
                .body(ApiResponse.success(
                        LoginResponse.of(result.accessToken(), 1800L, result.member())
                ));
    }

    /** refreshToken을 jwt.refresh-expiration 설정값 만료의 HttpOnly 쿠키로 생성 — AuthController와 동일한 설정 */
    private ResponseCookie refreshCookie(String token) {
        return ResponseCookie.from("refreshToken", token)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .maxAge(Duration.ofMillis(refreshExpirationMillis))
                .sameSite("None")
                .build();
    }
}
