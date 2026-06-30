package com.caremate.audit.service;

import com.caremate.audit.entity.AuditStatus;
import com.caremate.audit.entity.DlqEntry;
import com.caremate.audit.entity.DlqStatus;
import com.caremate.audit.dto.AuditLogResponse;
import com.caremate.audit.dto.DlqEntryResponse;
import com.caremate.audit.dto.DlqRetryResultResponse;
import com.caremate.audit.repository.AuditLogRepository;
import com.caremate.audit.repository.DlqEntryRepository;
import com.caremate.claim.service.ClaimPackageService;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.global.response.PageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * DLQ 항목 조회, 개별 재시도, 일괄 재시도 및 감사 로그 조회 서비스.
 *
 * 재시도 흐름:
 *   retryDlqItem → ClaimPackageService.requestClaimAndDownload
 *   성공: AuditService.recordSuccess (REQUIRES_NEW) → DLQ RESOLVED
 *   실패: AuditService.recordFailure (REQUIRES_NEW) → DLQ retryCount++
 *
 * retryAllPendingDlqItemsAsync: @Async → 컨트롤러는 즉시 202 반환, 백그라운드 처리.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DlqService {

    private final DlqEntryRepository dlqEntryRepository;
    private final AuditLogRepository auditLogRepository;
    private final ClaimPackageService claimPackageService;

    public PageResponse<DlqEntryResponse> getDlqList(Pageable pageable) {
        return PageResponse.of(
                dlqEntryRepository.findAllByOrderByFirstFailedAtDesc(pageable)
                        .map(DlqEntryResponse::from)
        );
    }

    public PageResponse<DlqEntryResponse> getDlqListByStatus(DlqStatus status, Pageable pageable) {
        return PageResponse.of(
                dlqEntryRepository.findByStatusOrderByFirstFailedAtDesc(status, pageable)
                        .map(DlqEntryResponse::from)
        );
    }

    public PageResponse<AuditLogResponse> getAuditLogs(Pageable pageable) {
        return PageResponse.of(
                auditLogRepository.findAllByOrderByCreatedAtDesc(pageable)
                        .map(AuditLogResponse::from)
        );
    }

    public PageResponse<AuditLogResponse> getAuditLogsByStatus(AuditStatus status, Pageable pageable) {
        return PageResponse.of(
                auditLogRepository.findByStatusOrderByCreatedAtDesc(status, pageable)
                        .map(AuditLogResponse::from)
        );
    }

    /**
     * DLQ 항목 개별 재시도.
     * ClaimPackageService를 재호출하며 AuditService가 결과에 따라 DLQ를 업데이트.
     */
    public DlqEntryResponse retryDlqItem(String dlqId) {
        DlqEntry entry = dlqEntryRepository.findByDlqId(dlqId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "DLQ 항목을 찾을 수 없습니다: " + dlqId));

        if (entry.getStatus() == DlqStatus.RESOLVED) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "이미 해결된 DLQ 항목입니다: " + dlqId);
        }

        log.info("[DLQ] 재시도 시작 dlqId={} orderId={} retryCount={}",
                dlqId, entry.getRepairOrderId(), entry.getRetryCount());

        try {
            claimPackageService.requestClaimAndDownload(entry.getRepairOrderId(), entry.getRequesterId());
            log.info("[DLQ] 재시도 성공 dlqId={}", dlqId);
        } catch (Exception e) {
            log.warn("[DLQ] 재시도 실패 dlqId={} error={}", dlqId, e.getMessage());
        }

        return dlqEntryRepository.findByDlqId(dlqId)
                .map(DlqEntryResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
    }

    /** PENDING/DEAD 상태 DLQ 전체 일괄 재시도 (동기 — 내부 로직) */
    public DlqRetryResultResponse retryAllPendingDlqItems() {
        List<DlqEntry> targets = dlqEntryRepository.findByStatusIn(
                List.of(DlqStatus.PENDING, DlqStatus.DEAD));

        int total = targets.size();
        int succeeded = 0;
        int failed = 0;

        for (DlqEntry entry : targets) {
            try {
                DlqEntryResponse result = retryDlqItem(entry.getDlqId());
                if (result.status() == DlqStatus.RESOLVED) succeeded++;
                else failed++;
            } catch (Exception e) {
                log.warn("[DLQ] 일괄 재시도 실패 dlqId={}", entry.getDlqId(), e);
                failed++;
            }
        }

        log.info("[DLQ] 일괄 재시도 완료 total={} succeeded={} failed={}", total, succeeded, failed);
        return new DlqRetryResultResponse(total, succeeded, failed,
                String.format("전체 %d건 중 %d건 성공, %d건 실패", total, succeeded, failed));
    }

    /**
     * 비동기 일괄 재시도 진입점 — 컨트롤러에서 호출.
     * @Async 프록시를 통해 별도 스레드에서 실행, 컨트롤러는 즉시 202 반환.
     */
    @Async
    public void retryAllPendingDlqItemsAsync() {
        log.info("[DLQ] 비동기 일괄 재시도 시작");
        DlqRetryResultResponse result = retryAllPendingDlqItems();
        log.info("[DLQ] 비동기 일괄 재시도 완료: {}", result.message());
    }

    public long getPendingDlqCount() {
        return dlqEntryRepository.countByStatus(DlqStatus.PENDING);
    }
}
