package com.caremate.auth.controller;

import com.caremate.auth.dto.*;
import com.caremate.auth.service.AuthService;
import com.caremate.global.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private static final String REFRESH_COOKIE_NAME = "refreshToken";
    private static final long ACCESS_TOKEN_EXPIRES_IN = 1800L;

    private final AuthService authService;

    // jwt.refresh-expiration(ms)과 항상 일치시키기 위해 쿠키 만료값을 설정에서 계산한다 (하드코딩 금지)
    @Value("${jwt.refresh-expiration}")
    private long refreshExpirationMillis;

    // 수리 고객 회원가입 API
    @PostMapping("/signup/customer")
    public ResponseEntity<ApiResponse<Map<String, Object>>> signupCustomer(@Valid @RequestBody CustomerSignupRequest req) {
        Long id = authService.signupCustomer(req);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(Map.of("memberId", id)));
    }

    // 수리점 회원가입 API
    @PostMapping("/signup/shop")
    public ResponseEntity<ApiResponse<ShopSignupResponse>> signupShop(@Valid @RequestBody ShopSignupRequest req) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(authService.signupShop(req)));
    }

    // 이메일 중복 체크 API
    @GetMapping("/check-email")
    public ApiResponse<Map<String, Boolean>> checkEmail(
            @RequestParam @NotBlank @Email String email) {
        boolean isDuplicated = authService.isEmailDuplicated(email);
        return ApiResponse.success(Map.of("isDuplicated", isDuplicated));
    }

    // 통합 로그인 API
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest req,
            HttpServletRequest httpRequest) {
        // httpRequest를 전달하여 서비스 레이어에서 접속 이력 저장 (IP, User-Agent 기록)
        LoginResult result = authService.login(req, httpRequest);
        return ResponseEntity
                .ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(result.refreshToken()).toString())
                .body(ApiResponse.success(LoginResponse.of(result.accessToken(), ACCESS_TOKEN_EXPIRES_IN, result.member())));
    }

    // 토큰 재발급 API
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<LoginResponse>> refreshToken(@CookieValue(value = REFRESH_COOKIE_NAME, required = false) String refreshToken) {
        LoginResult result = authService.refreshToken(refreshToken);
        return ResponseEntity
                .ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(result.refreshToken()).toString())
                .body(ApiResponse.success(LoginResponse.of(result.accessToken(), ACCESS_TOKEN_EXPIRES_IN, result.member())));
    }

    // 로그아웃 API
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(@AuthenticationPrincipal Long memberId, HttpServletRequest request) {
        String accessToken = resolveAccess(request);
        authService.logout(memberId, accessToken);
        ResponseCookie expired = ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(true)
                .path("/").maxAge(0).sameSite("None").build();

        return ResponseEntity
                .ok()
                .header(HttpHeaders.SET_COOKIE, expired.toString())
                .body(ApiResponse.success());
    }

    private ResponseCookie refreshCookie(String token) {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, token)
                .httpOnly(true).secure(true).path("/")
                .maxAge(Duration.ofMillis(refreshExpirationMillis)).sameSite("None").build();
    }

    private String resolveAccess(HttpServletRequest request) {
        String h = request.getHeader("Authorization");
        return (h != null && h.startsWith("Bearer ")) ? h.substring(7) : "";
    }

}
