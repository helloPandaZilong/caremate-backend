package com.caremate.batch.job;

import com.caremate.batch.entity.BatchExecutionLog;
import com.caremate.batch.entity.MonthlySettlement;
import com.caremate.batch.repository.BatchExecutionLogRepository;
import com.caremate.batch.repository.MonthlySettlementRepository;
import com.caremate.notification.event.BatchCompletedEvent;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.payment.entity.Payment;
import com.caremate.payment.repository.PaymentRepository;
import com.caremate.settlement.entity.InsuranceClaim;
import com.caremate.settlement.repository.InsuranceClaimRepository;
import com.caremate.shop.entity.RepairShop;
import com.caremate.shop.repository.RepairShopRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class MonthlySettlementBatchJob {

    private final PaymentRepository paymentRepository;
    private final RepairOrderRepository repairOrderRepository;
    private final RepairShopRepository repairShopRepository;
    private final MonthlySettlementRepository monthlySettlementRepository;
    private final BatchExecutionLogRepository batchExecutionLogRepository;
    private final InsuranceClaimRepository insuranceClaimRepository;
    private final ApplicationEventPublisher eventPublisher;

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    /**
     * 월말 정산 배치 자동 실행
     * 매달 말일 자정 실행
     */
    @Scheduled(cron = "0 0 0 L * ?", zone = "Asia/Seoul")
    public void runMonthlySettlement() {
        String settlementMonth = YearMonth.now().format(MONTH_FORMATTER);
        log.info("[월말 배치] 시작 — settlementMonth={}", settlementMonth);
        execute(settlementMonth);
    }

    /**
     * 배치 실행 (자동 + 수동 공용)
     */
    @Transactional
    public void execute(String settlementMonth) {
        // 1. 중복 실행 방지 — 동일 연월 SUCCESS 레코드 존재 시 중단
        if (batchExecutionLogRepository.existsBySettlementMonthAndStatus(settlementMonth, "SUCCESS")) {
            log.warn("[월말 배치] 이미 실행된 배치 — settlementMonth={}", settlementMonth);
            throw new IllegalStateException("이미 실행된 배치입니다: " + settlementMonth);
        }

        LocalDateTime executedAt = LocalDateTime.now();
        int targetShopCount = 0;
        int successCount = 0;
        int failCount = 0;
        long totalAmount = 0L;

        try {
            // 2. 당월 PAYMENT_COMPLETED 결제 목록 조회
            List<Payment> payments = paymentRepository.findCompletedPaymentsByMonth(settlementMonth);

            if (payments.isEmpty()) {
                log.info("[월말 배치] 당월 결제 건 없음 — settlementMonth={}", settlementMonth);
                saveBatchLog(settlementMonth, executedAt, 0, 0, 0, 0L, "SUCCESS");
                return;
            }

            // 3. 수리점별 그룹핑
            Map<Long, List<Payment>> paymentsByShop = payments.stream()
                    .collect(Collectors.groupingBy(payment -> {
                        RepairOrder order = repairOrderRepository.findById(payment.getRepairOrderId())
                                .orElseThrow(() -> new IllegalStateException(
                                        "주문 없음: repairOrderId=" + payment.getRepairOrderId()));
                        return order.getRepairShopId();
                    }));

            targetShopCount = paymentsByShop.size();

            // 4. 수리점별 Step 처리
            for (Map.Entry<Long, List<Payment>> entry : paymentsByShop.entrySet()) {
                Long repairShopId = entry.getKey();
                List<Payment> shopPayments = entry.getValue();

                try {
                    long shopTotal = processShopSettlement(
                            repairShopId, shopPayments, settlementMonth);
                    totalAmount += shopTotal;
                    successCount++;
                } catch (Exception e) {
                    log.error("[월말 배치] 수리점 Step 실패 — repairShopId={}, error={}",
                            repairShopId, e.getMessage());
                    failCount++;
                }
            }

            // 5. 배치 로그 저장
            String status = failCount == 0 ? "SUCCESS"
                    : (successCount == 0 ? "FAILED" : "PARTIAL_FAIL");
            saveBatchLog(settlementMonth, executedAt, targetShopCount,
                    successCount, failCount, totalAmount, status);

            log.info("[월말 배치] 완료 — settlementMonth={}, success={}, fail={}, total={}",
                    settlementMonth, successCount, failCount, totalAmount);

        } catch (Exception e) {
            log.error("[월말 배치] 전체 실패 — settlementMonth={}, error={}", settlementMonth, e.getMessage());
            saveBatchLog(settlementMonth, executedAt, targetShopCount,
                    successCount, failCount, totalAmount, "FAILED");
            throw e;
        }
    }

    /**
     * 수리점별 정산 처리
     */
    private long processShopSettlement(Long repairShopId, List<Payment> payments,
                                        String settlementMonth) {
        // 1. 월 누적 집계
        long totalPaymentAmount = payments.stream()
                .mapToLong(p -> p.getTotalPaidAmount())
                .sum();
        long totalExpectedRefundAmount = payments.stream()
                .mapToLong(p -> p.getExpectedRefundAmount())
                .sum();
        int orderCount = payments.size();

        // 2. monthly_settlements 저장 (UNIQUE 보장)
        monthlySettlementRepository.save(
                MonthlySettlement.builder()
                        .repairShopId(repairShopId)
                        .settlementMonth(settlementMonth)
                        .totalPaymentAmount(totalPaymentAmount)
                        .orderCount(orderCount)
                        .totalExpectedRefundAmount(totalExpectedRefundAmount)
                        .createdAt(LocalDateTime.now())
                        .build()
        );

        // 3. insurance_claims.status → SETTLED
        payments.forEach(payment -> {
            List<InsuranceClaim> claims = insuranceClaimRepository.findByPaymentId(payment.getId());
            claims.forEach(claim -> {
                if (!"VOID".equals(claim.getStatus())) {
                    // CALCULATED 또는 PACKAGE_READY → SETTLED
                    insuranceClaimRepository.save(toSettled(claim));
                }
            });
        });

        // 4. 수리점 회원에게 BATCH_COMPLETED 알림 발송
        repairShopRepository.findById(repairShopId).ifPresent(shop -> {
            eventPublisher.publishEvent(new BatchCompletedEvent(
                    shop.getMemberId(),
                    settlementMonth,
                    orderCount,
                    totalPaymentAmount
            ));
        });

        log.info("[월말 배치] 수리점 Step 완료 — repairShopId={}, orderCount={}, totalAmount={}",
                repairShopId, orderCount, totalPaymentAmount);

        return totalPaymentAmount;
    }

    /**
     * InsuranceClaim 상태를 SETTLED로 변경한 새 객체 반환
     * (InsuranceClaim에 setter 없으므로 Builder로 재생성 — 5번 엔티티 교체 시 수정)
     */
    private InsuranceClaim toSettled(InsuranceClaim claim) {
        return InsuranceClaim.builder()
                .paymentId(claim.getPaymentId())
                .memberInsurancePolicyId(claim.getMemberInsurancePolicyId())
                .claimOrder(claim.getClaimOrder())
                .baseAmount(claim.getBaseAmount())
                .expectedAmount(claim.getExpectedAmount())
                .status("SETTLED")
                .claimMonth(claim.getClaimMonth())
                .createdAt(claim.getCreatedAt())
                .build();
    }

    /**
     * 배치 실행 로그 저장
     */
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
}
