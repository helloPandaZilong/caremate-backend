package com.caremate.batch.job;

import com.caremate.batch.entity.MonthlySettlement;
import com.caremate.batch.repository.MonthlySettlementRepository;
import com.caremate.notification.event.BatchCompletedEvent;
import com.caremate.payment.entity.Payment;
import com.caremate.settlement.entity.InsuranceClaim;
import com.caremate.settlement.repository.InsuranceClaimRepository;
import com.caremate.shop.repository.RepairShopRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 수리점별 정산 Step — 독립 트랜잭션.
 *
 * MonthlySettlementBatchJob 의 execute() 는 @Transactional 이지만,
 * Step 하나가 실패해도 다른 Step 과 배치 로그 저장에 영향을 주면 안 된다.
 * REQUIRES_NEW 로 분리하여 Step 실패 시 해당 Step 만 롤백되도록 한다.
 *
 * 주의: 같은 Bean 내부 호출은 프록시를 타지 않으므로 반드시 별도 Bean 으로 분리.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ShopSettlementStepExecutor {

    private final MonthlySettlementRepository monthlySettlementRepository;
    private final InsuranceClaimRepository insuranceClaimRepository;
    private final RepairShopRepository repairShopRepository;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 수리점 1개 Step 처리. 독립 트랜잭션으로 실행.
     *
     * @param claimMap paymentId → InsuranceClaim 목록 (배치에서 한 번에 조회된 것)
     * @return 해당 수리점 월 매출 합계
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public long execute(Long repairShopId, List<Payment> payments,
                        String settlementMonth,
                        Map<Long, List<InsuranceClaim>> claimMap) {

        // 1. 월 누적 집계
        long totalPaymentAmount = payments.stream()
                .mapToLong(Payment::getTotalPaidAmount)
                .sum();
        long totalExpectedRefundAmount = payments.stream()
                .mapToLong(Payment::getExpectedRefundAmount)
                .sum();
        int orderCount = payments.size();

        // 2. monthly_settlements 저장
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

        // 3. insurance_claims.status → SETTLED (claimMap 에서 get — DB 조회 없음)
        payments.forEach(payment -> {
            List<InsuranceClaim> claims = claimMap.getOrDefault(payment.getId(), List.of());
            claims.forEach(claim -> {
                if (claim.getStatus() == InsuranceClaim.ClaimStatus.PACKAGE_READY) {
                    claim.markSettled();
                    insuranceClaimRepository.save(claim);
                } else if (claim.getStatus() == InsuranceClaim.ClaimStatus.CALCULATED) {
                    claim.markPackageReady();
                    claim.markSettled();
                    insuranceClaimRepository.save(claim);
                }
            });
        });

        // 4. 수리점 회원에게 BATCH_COMPLETED 알림
        repairShopRepository.findById(repairShopId).ifPresent(shop ->
                eventPublisher.publishEvent(new BatchCompletedEvent(
                        shop.getMemberId(), settlementMonth, orderCount, totalPaymentAmount))
        );

        log.info("[월말 배치] 수리점 Step 완료 — repairShopId={}, orderCount={}, totalAmount={}",
                repairShopId, orderCount, totalPaymentAmount);

        return totalPaymentAmount;
    }
}
