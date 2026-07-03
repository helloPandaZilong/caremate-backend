package com.caremate.batch.job;

import com.caremate.batch.entity.BatchExecutionLog;
import com.caremate.batch.repository.BatchExecutionLogRepository;
import com.caremate.notification.event.BatchFailedEvent;
import com.caremate.notification.service.AdminMemberProvider;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.payment.entity.Payment;
import com.caremate.payment.repository.PaymentRepository;
import com.caremate.settlement.entity.InsuranceClaim;
import com.caremate.settlement.repository.InsuranceClaimRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class MonthlySettlementBatchJob {

    private final AdminMemberProvider adminMemberProvider;
    private final ApplicationEventPublisher eventPublisher;
    private final PaymentRepository paymentRepository;
    private final RepairOrderRepository repairOrderRepository;
    private final BatchExecutionLogRepository batchExecutionLogRepository;
    private final InsuranceClaimRepository insuranceClaimRepository;
    private final ShopSettlementStepExecutor stepExecutor;

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    /**
     * 월말 정산 배치 자동 실행 — 매달 말일 자정
     */
    @Scheduled(cron = "0 0 0 L * ?", zone = "Asia/Seoul")
    public void runMonthlySettlement() {
        String settlementMonth = YearMonth.now().format(MONTH_FORMATTER);
        log.info("[월말 배치] 시작 — settlementMonth={}", settlementMonth);
        execute(settlementMonth);
    }

    /**
     * 배치 실행 (자동 + 수동 공용).
     *
     * @Transactional 제거 — Step 은 REQUIRES_NEW(ShopSettlementStepExecutor)로 독립 처리.
     * 전체 트랜잭션으로 묶으면 Step 실패 시 rollback-only 마킹으로 배치 로그 저장도 실패함.
     */
    public void execute(String settlementMonth) {

        // 1. 중복 실행 방지
        if (batchExecutionLogRepository.existsBySettlementMonthAndStatus(settlementMonth, "SUCCESS")) {
            log.warn("[월말 배치] 이미 실행된 배치 — settlementMonth={}", settlementMonth);
            throw new IllegalStateException("이미 실행된 배치입니다: " + settlementMonth);
        }

        LocalDateTime executedAt = LocalDateTime.now();
        int targetShopCount = 0;
        int successCount = 0;
        int failCount = 0;
        long totalAmount = 0L;
        List<String> failedReasons = new ArrayList<>();

        try {
            // 2. 당월 PAYMENT_COMPLETED 결제 목록 조회
            List<Payment> payments = paymentRepository.findCompletedPaymentsByMonth(settlementMonth);

            if (payments.isEmpty()) {
                log.info("[월말 배치] 당월 결제 건 없음 — settlementMonth={}", settlementMonth);
                saveBatchLog(settlementMonth, executedAt, 0, 0, 0, 0L, "SUCCESS");
                return;
            }

            // 3. RepairOrder 한 번에 조회 (N+1 방지)
            List<Long> repairOrderIds = payments.stream()
                    .map(Payment::getRepairOrderId)
                    .toList();
            Map<Long, RepairOrder> orderMap = repairOrderRepository.findAllById(repairOrderIds)
                    .stream()
                    .collect(Collectors.toMap(RepairOrder::getId, o -> o));

            // 4. 수리점별 그룹핑
            Map<Long, List<Payment>> paymentsByShop = payments.stream()
                    .collect(Collectors.groupingBy(payment -> {
                        RepairOrder order = orderMap.get(payment.getRepairOrderId());
                        if (order == null) {
                            throw new IllegalStateException(
                                    "주문 없음: repairOrderId=" + payment.getRepairOrderId());
                        }
                        return order.getRepairShopId();
                    }));

            targetShopCount = paymentsByShop.size();

            // 5. InsuranceClaim 한 번에 조회 (N+1 방지)
            List<Long> paymentIds = payments.stream()
                    .map(Payment::getId)
                    .toList();
            Map<Long, List<InsuranceClaim>> claimMap = insuranceClaimRepository
                    .findAllByPaymentIdIn(paymentIds)
                    .stream()
                    .collect(Collectors.groupingBy(InsuranceClaim::getPaymentId));

            // 6. 수리점별 Step 처리 — 각 Step 은 REQUIRES_NEW 독립 트랜잭션
            for (Map.Entry<Long, List<Payment>> entry : paymentsByShop.entrySet()) {
                Long repairShopId = entry.getKey();
                List<Payment> shopPayments = entry.getValue();

                try {
                    long shopTotal = stepExecutor.execute(
                            repairShopId, shopPayments, settlementMonth, claimMap);
                    totalAmount += shopTotal;
                    successCount++;
                } catch (Exception e) {
                    log.error("[월말 배치] 수리점 Step 실패 — repairShopId={}, error={}",
                            repairShopId, e.getMessage());

                    failCount++;

                    failedReasons.add(
                            "repairShopId=" + repairShopId + ", reason=" + e.getMessage()
                    );
                }
            }

            // 7. 배치 로그 저장
            String status = failCount == 0 ? "SUCCESS"
                    : (successCount == 0 ? "FAILED" : "PARTIAL_FAIL");
            saveBatchLog(settlementMonth, executedAt, targetShopCount,
                    successCount, failCount, totalAmount, status);

            log.info("[월말 배치] 완료 — settlementMonth={}, success={}, fail={}, total={}",
                    settlementMonth, successCount, failCount, totalAmount);

            // 8. 실패/부분실패 시 관리자 알림
            if (!"SUCCESS".equals(status)) {
                String reason = failedReasons.isEmpty()
                        ? "월말 정산 배치 처리 중 실패가 발생했습니다."
                        : String.join(" / ", failedReasons);

                notifyBatchFailed(settlementMonth, status, reason);
            }

        } catch (Exception e) {
            log.error("[월말 배치] 전체 실패 — settlementMonth={}, error={}",
                    settlementMonth, e.getMessage());

            saveBatchLog(settlementMonth, executedAt, targetShopCount,
                    successCount, failCount, totalAmount, "FAILED");

            notifyBatchFailed(
                    settlementMonth,
                    "FAILED",
                    "전체 배치 실패: " + e.getMessage()
            );

            throw e;
        }
    }

    private void saveBatchLog(String settlementMonth, LocalDateTime executedAt,
                               int targetShopCount, int successCount, int failCount,
                               long totalAmount, String status) {
        batchExecutionLogRepository.save(
                BatchExecutionLog.builder()
                        .settlementMonth(settlementMonth)
                        .executedAt(executedAt)
                        .targetShopCount(targetShopCount)
                        .successCount(successCount)
                        .failCount(failCount)
                        .totalAmount(totalAmount)
                        .status(status)
                        .build()
        );
    }

    private void notifyBatchFailed(String settlementMonth, String status, String reason) {
        try {
            String messageReason = "[" + status + "] " + reason;

            adminMemberProvider.findActiveAdminMemberIds()
                    .forEach(adminId -> eventPublisher.publishEvent(
                            new BatchFailedEvent(
                                    adminId,
                                    settlementMonth,
                                    messageReason
                            )
                    ));

            log.info("[월말 배치] 실패 알림 발행 완료 — settlementMonth={}, status={}",
                    settlementMonth, status);

        } catch (Exception notificationError) {
            log.error("[월말 배치] 실패 알림 발행 실패 — settlementMonth={}, error={}",
                    settlementMonth, notificationError.getMessage());
        }
    }

}
