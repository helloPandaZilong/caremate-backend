package com.caremate.settlement.repository;

import com.caremate.settlement.entity.SettlementEngineLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 기능 A(결제 후 정산 엔진 - 성공/실패 일지 기록)
 */
public interface SettlementEngineLogRepository extends JpaRepository<SettlementEngineLog, Long> {

    List<SettlementEngineLog> findByRepairOrderIdOrderByExecutedAtDesc(Long repairOrderId);
}