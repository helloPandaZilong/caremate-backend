package com.caremate.admin.service;

import com.caremate.admin.dto.*;
import com.caremate.admin.repository.LoginHistoryRepository;
import com.caremate.auth.service.RefreshTokenService;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.member.entity.Member;
import com.caremate.member.entity.Role;
import com.caremate.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 관리자 마이페이지 서비스.
 *
 * 프로필 조회/수정, 비밀번호 변경, 접속 이력 조회 기능을 제공한다.
 * 비밀번호 변경 시 기존 JWT 토큰을 Redis 블랙리스트에 추가하여 즉시 무효화한다.
 */
@Service
@RequiredArgsConstructor
public class AdminProfileService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;
    private final LoginHistoryRepository loginHistoryRepository;

    /**
     * 관리자 프로필 조회.
     *
     * @param adminId SecurityContext에서 추출한 현재 관리자 memberId
     * @return 관리자 기본 정보 응답 DTO (password 제외)
     */
    @Transactional(readOnly = true)
    public AdminProfileResponse getProfile(Long adminId) {
        Member admin = findAdmin(adminId);
        return AdminProfileResponse.from(admin);
    }

    /**
     * 관리자 기본 정보 수정 (이름, 전화번호만 변경 가능).
     *
     * @param adminId  현재 관리자 memberId
     * @param request  수정 요청 DTO (name, phoneNumber)
     * @return 수정된 정보가 반영된 응답 DTO
     */
    @Transactional
    public AdminProfileResponse updateProfile(Long adminId, AdminProfileUpdateRequest request) {
        Member admin = findAdmin(adminId);
        admin.updateProfile(request.name(), request.phoneNumber());
        return AdminProfileResponse.from(admin);
    }

    /**
     * 비밀번호 변경.
     *
     * 처리 순서:
     * 1. 현재 비밀번호 BCrypt 대조 — 불일치 시 WRONG_PASSWORD 예외
     * 2. 새 비밀번호와 확인 비밀번호 일치 검증 — 불일치 시 PASSWORD_CONFIRM_MISMATCH 예외
     * 3. 새 비밀번호 BCrypt 인코딩 후 저장
     * 4. 현재 액세스 토큰 블랙리스트 추가 (즉시 무효화)
     * 5. Redis에서 리프레시 토큰 삭제 → 재발급 불가 → 강제 재로그인 유도
     *
     * @param adminId          현재 관리자 memberId
     * @param currentAccessToken  요청 헤더에서 추출한 현재 액세스 토큰
     * @param request          비밀번호 변경 요청 DTO
     */
    @Transactional
    public void changePassword(Long adminId, String currentAccessToken, PasswordChangeRequest request) {
        Member admin = findAdmin(adminId);

        // 현재 비밀번호 일치 확인
        if (!passwordEncoder.matches(request.currentPassword(), admin.getPassword())) {
            throw new BusinessException(ErrorCode.WRONG_PASSWORD);
        }

        // 새 비밀번호 ↔ 확인 비밀번호 일치 확인
        if (!request.newPassword().equals(request.newPasswordConfirm())) {
            throw new BusinessException(ErrorCode.PASSWORD_CONFIRM_MISMATCH);
        }

        // 새 비밀번호 저장
        admin.updatePassword(passwordEncoder.encode(request.newPassword()));

        // 기존 액세스 토큰 블랙리스트 추가 → 즉시 무효화
        if (currentAccessToken != null && !currentAccessToken.isBlank()) {
            refreshTokenService.blacklistRefreshToken(currentAccessToken);
        }

        // 리프레시 토큰 삭제 → 재발급 불가 → 프론트에서 로그아웃 처리 필요
        refreshTokenService.removeRefreshToken(adminId);
    }

    /**
     * 최근 접속 이력 조회 (최대 20건, 최신순).
     *
     * MongoDB login_history 컬렉션에서 조회한다.
     * 로그인 시점에 AuthService 또는 GoogleOAuth2Service에서 이력이 저장된다.
     *
     * @param adminId 현재 관리자 memberId
     * @return 최대 20건의 접속 이력 DTO 목록
     */
    @Transactional(readOnly = true)
    public List<LoginHistoryResponse> getLoginHistory(Long adminId) {
        return loginHistoryRepository
                .findTop20ByMemberIdOrderByLoginAtDesc(adminId)
                .stream()
                .map(LoginHistoryResponse::from)
                .toList();
    }

    /**
     * memberId로 관리자 Member 조회 — ADMIN 역할 검증 포함.
     *
     * ADMIN이 아닌 계정으로 접근을 시도할 경우 FORBIDDEN 예외를 던진다.
     * (SecurityConfig에서 hasRole("ADMIN") 설정이 선행되어야 하지만 서비스 레이어에서도 이중 검증)
     *
     * @param adminId 조회할 memberId
     * @return Admin Member 엔티티
     */
    private Member findAdmin(Long adminId) {
        Member member = memberRepository.findById(adminId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        // ADMIN 역할 이중 검증 (SecurityConfig hasRole 선행이지만 방어적으로 추가)
        if (member.getRole() != Role.ADMIN) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        return member;
    }
}
