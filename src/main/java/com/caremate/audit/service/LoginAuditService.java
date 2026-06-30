package com.caremate.audit.service;

import com.caremate.admin.dto.LoginHistoryResponse;
import com.caremate.admin.repository.LoginHistoryRepository;
import com.caremate.global.response.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * 로그인 접속 이력 감사 서비스.
 * 관리자 감사 탭에서 전체 회원의 로그인 이력을 조회한다.
 * 성공/실패 및 역할(role) 복합 필터를 지원한다.
 */
@Service
@RequiredArgsConstructor
public class LoginAuditService {

    private final LoginHistoryRepository loginHistoryRepository;

    public PageResponse<LoginHistoryResponse> getLogs(Pageable pageable) {
        return PageResponse.of(
                loginHistoryRepository.findAllByOrderByLoginAtDesc(pageable)
                        .map(LoginHistoryResponse::from)
        );
    }

    public PageResponse<LoginHistoryResponse> getLogsBySuccess(boolean success, Pageable pageable) {
        return PageResponse.of(
                loginHistoryRepository.findBySuccessOrderByLoginAtDesc(success, pageable)
                        .map(LoginHistoryResponse::from)
        );
    }

    public PageResponse<LoginHistoryResponse> getLogsByRole(String role, Pageable pageable) {
        return PageResponse.of(
                loginHistoryRepository.findByRoleOrderByLoginAtDesc(role, pageable)
                        .map(LoginHistoryResponse::from)
        );
    }

    public PageResponse<LoginHistoryResponse> getLogsBySuccessAndRole(
            boolean success, String role, Pageable pageable) {
        return PageResponse.of(
                loginHistoryRepository.findBySuccessAndRoleOrderByLoginAtDesc(success, role, pageable)
                        .map(LoginHistoryResponse::from)
        );
    }

    // 이름 검색 (부분 일치) — success/role 복합 필터와 조합

    public PageResponse<LoginHistoryResponse> getLogsByName(String name, Pageable pageable) {
        return PageResponse.of(
                loginHistoryRepository.findByNameContainingIgnoreCaseOrderByLoginAtDesc(name, pageable)
                        .map(LoginHistoryResponse::from)
        );
    }

    public PageResponse<LoginHistoryResponse> getLogsByNameAndSuccess(String name, boolean success, Pageable pageable) {
        return PageResponse.of(
                loginHistoryRepository.findByNameContainingIgnoreCaseAndSuccessOrderByLoginAtDesc(name, success, pageable)
                        .map(LoginHistoryResponse::from)
        );
    }

    public PageResponse<LoginHistoryResponse> getLogsByNameAndRole(String name, String role, Pageable pageable) {
        return PageResponse.of(
                loginHistoryRepository.findByNameContainingIgnoreCaseAndRoleOrderByLoginAtDesc(name, role, pageable)
                        .map(LoginHistoryResponse::from)
        );
    }

    public PageResponse<LoginHistoryResponse> getLogsByNameAndSuccessAndRole(
            String name, boolean success, String role, Pageable pageable) {
        return PageResponse.of(
                loginHistoryRepository.findByNameContainingIgnoreCaseAndSuccessAndRoleOrderByLoginAtDesc(name, success, role, pageable)
                        .map(LoginHistoryResponse::from)
        );
    }
}
