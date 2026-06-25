package com.caremate.admin.support;

import com.caremate.member.entity.Member;
import com.caremate.member.entity.MemberStatus;
import com.caremate.member.entity.Role;
import com.caremate.member.repository.MemberRepository;
import com.caremate.notification.service.AdminMemberProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * AdminMemberProvider 인터페이스의 실제 JPA 구현체.
 *
 * 역할: 관리자 알림 수신자 포트(AdminMemberProvider)에 실제 DB 조회를 연결합니다.
 *
 * 이 빈이 등록되면 notification 패키지의 EmptyAdminMemberProvider는
 * @ConditionalOnMissingBean 조건에 의해 자동으로 비활성화됩니다.
 *
 * 사용처: AdminAlertService — 알림 발송 3회 실패 시 ACTIVE 상태 관리자 전원에게 장애 알림을 생성합니다.
 */
@Component
@RequiredArgsConstructor
public class JpaMemberAdminProvider implements AdminMemberProvider {

    private final MemberRepository memberRepository;

    /**
     * ACTIVE 상태인 관리자 계정의 memberId 목록을 반환합니다.
     *
     * - Role.ADMIN + MemberStatus.ACTIVE 조건으로 조회
     * - 알림 생성에는 ID만 필요하므로 Member → Long 으로 변환
     * - MemberRepository.findByRoleAndStatus()를 재사용 (신규 쿼리 추가 없음)
     */
    @Override
    public List<Long> findActiveAdminMemberIds() {
        return memberRepository
                .findByRoleAndStatus(Role.ADMIN, MemberStatus.ACTIVE)
                .stream()
                .map(Member::getId)
                .toList();
    }
}
