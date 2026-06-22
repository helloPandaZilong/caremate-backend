package com.caremate.member.repository;

import com.caremate.member.entity.Member;
import com.caremate.member.entity.MemberStatus;
import com.caremate.member.entity.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    // email 중복 검사
    boolean existsByEmail(String email);
    
    // 계정 조회
    Optional<Member> findByEmail(String email);

    // 권한 및 계정 목록 전체 조회
    Page<Member> findByRole(Role role, Pageable pageable);
    // 권한별 계정 검색
    Page<Member> findByRoleAndNameContaining(Role role, String keyword, Pageable pageable);
    // 계정 상태별 조회
    Page<Member> findByRoleAndStatus(Role role, MemberStatus status, Pageable pageable);
}