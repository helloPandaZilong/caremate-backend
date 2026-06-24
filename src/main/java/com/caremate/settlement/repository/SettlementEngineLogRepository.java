package com.caremate.settlement.repository;

import com.caremate.settlement.entity.SettlementEngineLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SettlementEngineLogRepository extends JpaRepository<SettlementEngineLog, Long> {

    List<SettlementEngineLog> findByRepairOrderIdOrderByExecutedAtDesc(Long repairOrderId);
}