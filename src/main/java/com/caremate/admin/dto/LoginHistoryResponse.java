package com.caremate.admin.dto;

import com.caremate.admin.entity.LoginHistory;

import java.time.LocalDateTime;

/**
 * 접속 이력 응답 DTO.
 *
 * MongoDB LoginHistory 도큐먼트의 내부 ID(_id)는 노출하지 않고,
 * 프론트엔드에서 필요한 이름·성공 여부·시각·IP·User-Agent 정보만 반환한다.
 */
public record LoginHistoryResponse(
        String name,
        String email,
        String role,
        boolean success,
        String ipAddress,
        String userAgent,
        LocalDateTime loginAt
) {
    /**
     * LoginHistory 도큐먼트 → 응답 DTO 변환 팩토리 메서드.
     *
     * @param history MongoDB 도큐먼트
     * @return 접속 이력 응답 DTO
     */
    public static LoginHistoryResponse from(LoginHistory history) {
        return new LoginHistoryResponse(
                history.getName(),
                history.getEmail(),
                history.getRole(),
                history.isSuccess(),
                history.getIpAddress(),
                history.getUserAgent(),
                history.getLoginAt()
        );
    }
}
