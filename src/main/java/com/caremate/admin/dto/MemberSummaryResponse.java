package com.caremate.admin.dto;

import com.caremate.member.entity.Member;
import java.time.LocalDateTime;

/**
 * 관리자 회원 목록 응답 DTO.
 *
 * Member 엔티티를 직접 반환하면 password 해시가 노출되므로,
 * 관리자 화면에 필요한 필드만 선택해 반환한다.
 *
 * @param id          회원 PK
 * @param name        이름
 * @param email       이메일
 * @param phoneNumber 연락처
 * @param role        역할 (CUSTOMER / REPAIR_SHOP / ADMIN)
 * @param status      계정 상태 (ACTIVE / INACTIVE / BLOCKED)
 * @param provider    가입 방식 (local / google)
 * @param createdAt   가입일시
 */
public record MemberSummaryResponse(
        Long id,
        String name,
        String email,
        String phoneNumber,
        String role,
        String status,
        String provider,
        LocalDateTime createdAt
) {
    public static MemberSummaryResponse from(Member member) {
        return new MemberSummaryResponse(
                member.getId(),
                member.getName(),
                member.getEmail(),
                member.getPhoneNumber(),
                member.getRole().name(),
                member.getStatus().name(),
                member.getProvider() != null ? member.getProvider() : "local",
                member.getCreatedAt()
        );
    }
}
