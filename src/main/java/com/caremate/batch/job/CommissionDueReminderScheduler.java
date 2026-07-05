package com.caremate.batch.job;

import com.caremate.batch.entity.MonthlySettlement;
import com.caremate.batch.repository.MonthlySettlementRepository;
import com.caremate.global.constant.PlatformPolicy;
import com.caremate.notification.event.FeePaymentDueSoonEvent;
import com.caremate.shop.entity.RepairShop;
import com.caremate.shop.repository.RepairShopRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Slf4j
@Component
@RequiredArgsConstructor
public class CommissionDueReminderScheduler {

    private final MonthlySettlementRepository monthlySettlementRepository;
    private final RepairShopRepository repairShopRepository;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 수수료 납부 마감 하루 전 알림
     * 매일 오전 9시에 실행
     */
    @Scheduled(cron = "0 0 9 * * *", zone = "Asia/Seoul")
    @Transactional
    public void sendDueSoonReminders() {
        String tomorrow = LocalDate.now()
                .plusDays(1)
                .format(DateTimeFormatter.ISO_LOCAL_DATE);

        var targets = monthlySettlementRepository
                .findByBillingStatusAndDueDateAndDueRemindedAtIsNull(
                        MonthlySettlement.BillingStatus.NOTIFIED,
                        tomorrow
                );

        for (MonthlySettlement settlement : targets) {
            RepairShop shop = repairShopRepository.findById(settlement.getRepairShopId())
                    .orElse(null);

            if (shop == null) {
                continue;
            }

            long feeAmount = PlatformPolicy.applyFee(settlement.getTotalPaymentAmount());

            eventPublisher.publishEvent(new FeePaymentDueSoonEvent(
                    shop.getMemberId(),
                    settlement.getId(),
                    settlement.getSettlementMonth(),
                    feeAmount,
                    settlement.getDueDate()
            ));

            settlement.markDueReminded();
        }

        if (!targets.isEmpty()) {
            log.info("[CommissionDueReminderScheduler] 수수료 납부 마감 하루 전 알림 {}건 발송", targets.size());
        }
    }
}