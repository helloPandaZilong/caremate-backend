package com.caremate.repair.repository;

import com.caremate.repair.entity.RepairReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 임시 Repository — 담당자의 실제 Repository 공유 시 교체
 */
public interface RepairReportRepository extends JpaRepository<RepairReport, Long> {

    Optional<RepairReport> findByRepairOrderId(Long repairOrderId);
}
