package com.caremate.audit.service;

import com.caremate.audit.dto.SettlementEngineLogResponse;
import com.caremate.global.response.PageResponse;
import com.caremate.settlement.entity.SettlementEngineLog;
import com.caremate.settlement.repository.SettlementEngineLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 정산 엔진 실행 이력 감사 서비스.
 * 관리자 감사 탭에서 정산 엔진의 성공/실패 이력을 조회한다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SettlementAuditService {

    private final SettlementEngineLogRepository settlementEngineLogRepository;

    public PageResponse<SettlementEngineLogResponse> getLogs(Pageable pageable) {
        return PageResponse.of(
                settlementEngineLogRepository.findAllByOrderByExecutedAtDesc(pageable)
                        .map(SettlementEngineLogResponse::from)
        );
    }

    public PageResponse<SettlementEngineLogResponse> getLogsByStatus(
            SettlementEngineLog.LogStatus status, Pageable pageable) {
        return PageResponse.of(
                settlementEngineLogRepository.findByStatusOrderByExecutedAtDesc(status, pageable)
                        .map(SettlementEngineLogResponse::from)
        );
    }

    public PageResponse<SettlementEngineLogResponse> getLogsByRepairOrderId(
            Long repairOrderId, Pageable pageable) {
        return PageResponse.of(
                settlementEngineLogRepository.findByRepairOrderIdOrderByExecutedAtDesc(repairOrderId, pageable)
                        .map(SettlementEngineLogResponse::from)
        );
    }

    public PageResponse<SettlementEngineLogResponse> getLogsByRepairOrderIdAndStatus(
            Long repairOrderId, SettlementEngineLog.LogStatus status, Pageable pageable) {
        return PageResponse.of(
                settlementEngineLogRepository.findByRepairOrderIdAndStatusOrderByExecutedAtDesc(repairOrderId, status, pageable)
                        .map(SettlementEngineLogResponse::from)
        );
    }
}
