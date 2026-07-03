package com.caremate.settlement.repository;

import com.caremate.settlement.entity.SettlementEngineLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 기능 A(결제 후 정산 엔진 - 성공/실패 일지 기록)
 */
public interface SettlementEngineLogRepository extends JpaRepository<SettlementEngineLog, Long> {

    List<SettlementEngineLog> findByRepairOrderIdOrderByExecutedAtDesc(Long repairOrderId);

    Page<SettlementEngineLog> findAllByOrderByExecutedAtDesc(Pageable pageable);

    Page<SettlementEngineLog> findByStatusOrderByExecutedAtDesc(SettlementEngineLog.LogStatus status, Pageable pageable);

    Page<SettlementEngineLog> findByRepairOrderIdOrderByExecutedAtDesc(Long repairOrderId, Pageable pageable);

    Page<SettlementEngineLog> findByRepairOrderIdAndStatusOrderByExecutedAtDesc(Long repairOrderId, SettlementEngineLog.LogStatus status, Pageable pageable);

    // 대시보드 — 정산 엔진 성공률 산출용
    long countByStatus(SettlementEngineLog.LogStatus status);
}