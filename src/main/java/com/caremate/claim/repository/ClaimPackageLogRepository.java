package com.caremate.claim.repository;

import com.caremate.claim.entity.ClaimPackageLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/**
 * 기능 C(청구하기(제출 패키지(zip) 다운로드)) — 청구 패키지 생성 로그 리포지토리.
 */
public interface ClaimPackageLogRepository extends JpaRepository<ClaimPackageLog, Long> {

    // 멱등 가드: 이 주문이 이미 청구(패키지 생성)됐는지
    boolean existsByRepairOrderId(Long repairOrderId);

    Optional<ClaimPackageLog> findByRepairOrderId(Long repairOrderId);

    // N+1 방지: 패키지가 생성된 repairOrderId 전체를 한 번에 조회
    // ClaimMonitoringService, ClaimRetryService 에서 Set 으로 변환 후 필터링에 사용
    @Query("SELECT l.repairOrderId FROM ClaimPackageLog l")
    List<Long> findAllPackagedOrderIds();
}