package com.caremate.claim.repository;

import com.caremate.claim.entity.ClaimPackageLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 기능 C(청구하기(제출 패키지(zip) 다운로드)) — 청구 패키지 생성 로그 리포지토리.
 */
public interface ClaimPackageLogRepository extends JpaRepository<ClaimPackageLog, Long> {

    // 멱등 가드: 이 주문이 이미 청구(패키지 생성)됐는지
    boolean existsByRepairOrderId(Long repairOrderId);

    Optional<ClaimPackageLog> findByRepairOrderId(Long repairOrderId);
}