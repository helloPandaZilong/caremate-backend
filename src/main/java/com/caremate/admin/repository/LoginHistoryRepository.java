package com.caremate.admin.repository;

import com.caremate.admin.entity.LoginHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * LoginHistory MongoDB 리포지토리.
 *
 * MongoRepository를 상속하므로 별도 구현 없이
 * Spring Data가 런타임에 프록시 객체를 자동 생성한다.
 */
public interface LoginHistoryRepository extends MongoRepository<LoginHistory, String> {

    // 관리자 계정 접근 이력 조회 (개별 회원용, 최대 20건)
    List<LoginHistory> findTop20ByMemberIdOrderByLoginAtDesc(Long memberId);

    // 감사 탭 — 전체 목록 최신순
    Page<LoginHistory> findAllByOrderByLoginAtDesc(Pageable pageable);

    // 성공/실패 필터
    Page<LoginHistory> findBySuccessOrderByLoginAtDesc(boolean success, Pageable pageable);

    // 역할 필터
    Page<LoginHistory> findByRoleOrderByLoginAtDesc(String role, Pageable pageable);

    // 성공/실패 + 역할 복합 필터
    Page<LoginHistory> findBySuccessAndRoleOrderByLoginAtDesc(boolean success, String role, Pageable pageable);

    // 이름 검색 (부분 일치, 대소문자 무시)
    Page<LoginHistory> findByNameContainingIgnoreCaseOrderByLoginAtDesc(String name, Pageable pageable);

    Page<LoginHistory> findByNameContainingIgnoreCaseAndSuccessOrderByLoginAtDesc(String name, boolean success, Pageable pageable);

    Page<LoginHistory> findByNameContainingIgnoreCaseAndRoleOrderByLoginAtDesc(String name, String role, Pageable pageable);

    Page<LoginHistory> findByNameContainingIgnoreCaseAndSuccessAndRoleOrderByLoginAtDesc(String name, boolean success, String role, Pageable pageable);
}
