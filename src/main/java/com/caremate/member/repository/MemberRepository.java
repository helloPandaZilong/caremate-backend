package com.caremate.member.repository;

import com.caremate.member.entity.Member;
import com.caremate.member.entity.MemberStatus;
import com.caremate.member.entity.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MemberRepository extends JpaRepository<Member, Long> {

    boolean existsByEmail(String email); // // email 중복 검사
    Optional<Member> findByEmail(String email); // // 계정 조회

    // 관리자 -> 목록 조회
    Page<Member> findByRole(Role role, Pageable pageable); // 권한 및 계정 목록 전체 조회
    Page<Member> findByRoleAndNameContaining(Role role, String keyword, Pageable pageable); // 권한별 계정 검색
    Page<Member> findByRoleAndStatus(Role role, MemberStatus status, Pageable pageable); // 계정 상태별 조회 (페이징)

    // 수리점 가입 승인 관리 — 페이징 없이 전체 목록 (승인 대기 건수가 많지 않으므로 in-memory 처리)
    List<Member> findByRoleAndStatus(Role role, MemberStatus status);

    // 소셜 로그인 — 제공자 + 제공자 고유 ID로 기존 연동 계정 조회
    Optional<Member> findByProviderAndSocialId(String provider, String socialId);
}