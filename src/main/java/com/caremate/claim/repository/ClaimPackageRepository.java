package com.caremate.claim.repository;

import com.caremate.claim.entity.ClaimPackage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 기능 B(결제 후 조회 - 보험 청구용 제출 패키지 조회/다운로드)
 */
public interface ClaimPackageRepository extends JpaRepository<ClaimPackage, Long> {

    /** 멱등 가드 / 재요청 시 기존 패키지 반환용 */
    Optional<ClaimPackage> findByRepairOrderId(Long repairOrderId);

    boolean existsByRepairOrderId(Long repairOrderId);
}