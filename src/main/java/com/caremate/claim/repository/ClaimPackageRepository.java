package com.caremate.claim.repository;

import com.caremate.claim.entity.ClaimPackage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ClaimPackageRepository extends JpaRepository<ClaimPackage, Long> {

    /** 멱등 가드 / 재요청 시 기존 패키지 반환용 */
    Optional<ClaimPackage> findByRepairOrderId(Long repairOrderId);

    boolean existsByRepairOrderId(Long repairOrderId);
}