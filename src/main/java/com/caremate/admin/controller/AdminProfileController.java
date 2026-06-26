package com.caremate.admin.controller;

import com.caremate.admin.dto.*;
import com.caremate.admin.service.AdminProfileService;
import com.caremate.global.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 관리자 마이페이지 API 컨트롤러.
 *
 * 모든 엔드포인트는 @PreAuthorize("hasRole('ADMIN')")으로 ADMIN 역할만 접근 가능하다.
 * JwtAuthFilter에서 SecurityContext에 저장된 memberId를 @AuthenticationPrincipal로 주입받는다.
 *
 * 엔드포인트 목록:
 *   GET  /api/admin/profile           — 프로필 조회
 *   PATCH /api/admin/profile          — 프로필 수정 (이름, 전화번호)
 *   PATCH /api/admin/profile/password — 비밀번호 변경 (기존 토큰 즉시 무효화)
 *   GET  /api/admin/profile/login-history — 최근 접속 이력 조회 (최대 20건)
 */
@RestController
@RequestMapping("/api/admin/profile")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminProfileController {

    private final AdminProfileService adminProfileService;

    /**
     * 관리자 프로필 조회.
     *
     * 현재 로그인된 관리자의 이름, 이메일, 전화번호, 가입일 등을 반환한다.
     *
     * @param adminId JwtAuthFilter에서 SecurityContext에 저장된 현재 관리자 memberId
     * @return 관리자 기본 정보 (password 제외)
     */
    @GetMapping
    public ApiResponse<AdminProfileResponse> getProfile(
            @AuthenticationPrincipal Long adminId) {
        return ApiResponse.success(adminProfileService.getProfile(adminId));
    }

    /**
     * 관리자 기본 정보 수정.
     *
     * 이메일은 로그인 식별자이므로 수정 불가. 이름과 전화번호만 변경 가능하다.
     *
     * @param adminId  현재 관리자 memberId
     * @param request  수정할 이름·전화번호
     * @return 수정 완료된 관리자 프로필
     */
    @PatchMapping
    public ApiResponse<AdminProfileResponse> updateProfile(
            @AuthenticationPrincipal Long adminId,
            @Valid @RequestBody AdminProfileUpdateRequest request) {
        return ApiResponse.success(adminProfileService.updateProfile(adminId, request));
    }

    /**
     * 비밀번호 변경.
     *
     * 변경 성공 시 현재 액세스 토큰을 Redis 블랙리스트에 추가하고
     * 리프레시 토큰을 삭제하여 모든 기기에서 즉시 로그아웃 처리된다.
     * 프론트엔드는 응답 수신 후 인증 정보를 초기화하고 /auth로 이동해야 한다.
     *
     * @param adminId        현재 관리자 memberId
     * @param request        현재 비밀번호·새 비밀번호·확인 비밀번호
     * @param httpRequest    액세스 토큰 추출을 위한 HttpServletRequest
     * @return 204 No Content (응답 바디 없음)
     */
    @PatchMapping("/password")
    public ResponseEntity<Void> changePassword(
            @AuthenticationPrincipal Long adminId,
            @Valid @RequestBody PasswordChangeRequest request,
            HttpServletRequest httpRequest) {

        // Authorization 헤더에서 "Bearer " 접두사를 제거하여 순수 토큰 추출
        String authHeader = httpRequest.getHeader("Authorization");
        String accessToken = (authHeader != null && authHeader.startsWith("Bearer "))
                ? authHeader.substring(7)
                : null;

        adminProfileService.changePassword(adminId, accessToken, request);

        // 204 No Content — 프론트엔드에서 로그아웃 처리 후 /auth로 이동
        return ResponseEntity.noContent().build();
    }

    /**
     * 최근 접속 이력 조회.
     *
     * MongoDB login_history 컬렉션에서 최근 20건을 최신순으로 반환한다.
     * 이력은 이메일 로그인 및 Google OAuth2 로그인 성공 시 자동으로 기록된다.
     *
     * @param adminId 현재 관리자 memberId
     * @return 최대 20건의 접속 이력 (loginAt, ipAddress, userAgent)
     */
    @GetMapping("/login-history")
    public ApiResponse<List<LoginHistoryResponse>> getLoginHistory(
            @AuthenticationPrincipal Long adminId) {
        return ApiResponse.success(adminProfileService.getLoginHistory(adminId));
    }
}
