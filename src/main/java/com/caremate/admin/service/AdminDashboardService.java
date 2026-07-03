package com.caremate.admin.service;

import com.caremate.admin.dto.DashboardResponse;
import com.caremate.audit.entity.AuditLog;
import com.caremate.audit.entity.AuditStatus;
import com.caremate.audit.entity.DlqStatus;
import com.caremate.audit.entity.IntegrityStatus;
import com.caremate.audit.repository.AuditLogRepository;
import com.caremate.audit.repository.DlqEntryRepository;
import com.caremate.audit.repository.PaymentIntegrityLogRepository;
import com.caremate.batch.repository.BatchExecutionLogRepository;
import com.caremate.batch.repository.MonthlySettlementRepository;
import com.caremate.payment.repository.PaymentRepository;
import com.caremate.settlement.entity.SettlementEngineLog;
import com.caremate.settlement.repository.SettlementEngineLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminDashboardService {

    private final PaymentRepository paymentRepository;
    private final MonthlySettlementRepository monthlySettlementRepository;
    private final SettlementEngineLogRepository settlementEngineLogRepository;
    private final AuditLogRepository auditLogRepository;
    private final DlqEntryRepository dlqEntryRepository;
    private final PaymentIntegrityLogRepository paymentIntegrityLogRepository;
    private final BatchExecutionLogRepository batchExecutionLogRepository;

    public DashboardResponse getDashboard() {
        return new DashboardResponse(
                buildMetrics(),
                buildMonthlyRevenue(),
                buildMonthlyClaimPackets(),
                buildRecentAnomalies()
        );
    }

    private DashboardResponse.MetricCards buildMetrics() {
        Long rawRevenue = paymentRepository.sumTotalPaidAmount();
        long totalRevenue = rawRevenue != null ? rawRevenue : 0L;

        Long rawSettlement = monthlySettlementRepository.sumTotalPaymentAmount();
        long totalSettlement = rawSettlement != null ? rawSettlement : 0L;

        long engineTotal = settlementEngineLogRepository.count();
        long engineSuccess = settlementEngineLogRepository.countByStatus(SettlementEngineLog.LogStatus.SUCCESS);
        double engineSuccessRate = engineTotal == 0
                ? 100.0
                : Math.round((double) engineSuccess / engineTotal * 1000.0) / 10.0;

        long claimTotal = auditLogRepository.count();
        long claimSuccess = auditLogRepository.countByStatus(AuditStatus.SUCCESS);
        double claimSuccessRate = claimTotal == 0
                ? 100.0
                : Math.round((double) claimSuccess / claimTotal * 1000.0) / 10.0;

        return new DashboardResponse.MetricCards(
                totalRevenue, totalSettlement, engineSuccessRate, claimSuccessRate);
    }

    private List<DashboardResponse.MonthlyRevenue> buildMonthlyRevenue() {
        List<Object[]> rows = paymentRepository.findMonthlyRevenue(sixMonthsAgo());
        return rows.stream()
                .map(row -> new DashboardResponse.MonthlyRevenue(
                        (String) row[0],
                        ((Number) row[1]).longValue()))
                .toList();
    }

    private List<DashboardResponse.MonthlyClaimPacket> buildMonthlyClaimPackets() {
        List<AuditLog> logs = auditLogRepository.findByCreatedAtAfterOrderByCreatedAtAsc(sixMonthsAgo());
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM");

        return logs.stream()
                .collect(Collectors.groupingBy(
                        log -> log.getCreatedAt().format(fmt),
                        TreeMap::new,
                        Collectors.toList()))
                .entrySet().stream()
                .map(entry -> {
                    List<AuditLog> monthLogs = entry.getValue();
                    long success = monthLogs.stream()
                            .filter(l -> l.getStatus() == AuditStatus.SUCCESS).count();
                    long failed = monthLogs.stream()
                            .filter(l -> l.getStatus() == AuditStatus.FAILED).count();
                    return new DashboardResponse.MonthlyClaimPacket(entry.getKey(), success, failed);
                })
                .toList();
    }

    private List<DashboardResponse.AnomalyItem> buildRecentAnomalies() {
        List<DlqStatus> dlqActive = List.of(DlqStatus.PENDING, DlqStatus.RETRYING, DlqStatus.DEAD);
        List<String> batchFail = List.of("PARTIAL_FAIL", "FAILED");

        List<DashboardResponse.AnomalyItem> combined = new ArrayList<>();

        dlqEntryRepository.findTop3ByStatusInOrderByLastFailedAtDesc(dlqActive)
                .forEach(dlq -> combined.add(new DashboardResponse.AnomalyItem(
                        "DLQ",
                        "청구 패킷 처리 실패: 주문 " + dlq.getOrderNo()
                                + " (" + dlq.getStatus().name() + ", 재시도 " + dlq.getRetryCount() + "회)",
                        dlq.getLastFailedAt())));

        paymentIntegrityLogRepository.findTop3ByStatusOrderByVerifiedAtDesc(IntegrityStatus.TAMPERED)
                .forEach(log -> combined.add(new DashboardResponse.AnomalyItem(
                        "결제_무결성",
                        "결제 무결성 위반 감지: 결제ID " + log.getPaymentId()
                                + " (" + log.getTotalPaidAmount() + "원)",
                        log.getVerifiedAt() != null ? log.getVerifiedAt() : log.getScannedAt())));

        batchExecutionLogRepository.findTop3ByStatusInOrderByExecutedAtDesc(batchFail)
                .forEach(log -> combined.add(new DashboardResponse.AnomalyItem(
                        "배치_정산",
                        "월 정산 배치 이상: " + log.getSettlementMonth()
                                + " (" + log.getStatus() + ", 실패 " + log.getFailCount() + "건)",
                        log.getExecutedAt())));

        return combined.stream()
                .filter(a -> a.occurredAt() != null)
                .sorted(Comparator.comparing(DashboardResponse.AnomalyItem::occurredAt).reversed())
                .limit(3)
                .toList();
    }

    private LocalDateTime sixMonthsAgo() {
        return LocalDateTime.now()
                .minusMonths(5)
                .withDayOfMonth(1)
                .withHour(0).withMinute(0).withSecond(0).withNano(0);
    }
}
