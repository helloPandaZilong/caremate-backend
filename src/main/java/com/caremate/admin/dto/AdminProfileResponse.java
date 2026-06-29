package com.caremate.admin.dto;

import com.caremate.member.entity.Member;

import java.time.LocalDateTime;

/**
 * 관리자 마이페이지 기본 정보 응답 DTO.
 *
 * password 필드를 제외하고 화면에 필요한 정보만 노출한다.
 * 마지막 로그인 시각은 MongoDB login_history에서 별도로 조회한다.
 */
public record AdminProfileResponse(
        Long id,
        String name,
        String email,
        String phoneNumber,
        String role,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    /**
     * Member 엔티티 → AdminProfileResponse 변환 팩토리 메서드.
     *
     * @param member 관리자 Member 엔티티
     * @return 프로필 응답 DTO
     */
    public static AdminProfileResponse from(Member member) {
        return new AdminProfileResponse(
                member.getId(),
                member.getName(),
                member.getEmail(),
                member.getPhoneNumber(),
                member.getRole().name(),
                member.getStatus().name(),
                member.getCreatedAt(),
                member.getUpdatedAt()
        );
    }
}
