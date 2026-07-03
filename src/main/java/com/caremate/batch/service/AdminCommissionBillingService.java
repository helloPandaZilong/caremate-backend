package com.caremate.batch.service;

import com.caremate.batch.dto.CommissionBillingPageResponse;
import com.caremate.batch.dto.CommissionBillingResponse;
import com.caremate.batch.entity.MonthlySettlement;
import com.caremate.batch.repository.MonthlySettlementRepository;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.notification.event.FeeChargeRequestedEvent;
import com.caremate.shop.entity.RepairShop;
import com.caremate.shop.repository.RepairShopRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminCommissionBillingService {

    private static final DateTimeFormatter NOTIFY_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final MonthlySettlementRepository monthlySettlementRepository;
    private final RepairShopRepository repairShopRepository;
    private final ApplicationEventPublisher eventPublisher;

    /** 특정 연월 수수료 청구 현황 페이징 조회 */
    @Transactional(readOnly = true)
    public CommissionBillingPageResponse getCommissionBillings(String yearMonth, int page, int size) {
        List<MonthlySettlement> all = monthlySettlementRepository.findBySettlementMonth(yearMonth);

        List<Long> shopIds = all.stream().map(MonthlySettlement::getRepairShopId).toList();
        Map<Long, RepairShop> shopMap = repairShopRepository.findAllById(shopIds)
                .stream()
                .collect(Collectors.toMap(RepairShop::getId, r -> r));

        // 전체 기준 집계 (요약 바용)
        long totalFeeAmount = all.stream()
                .mapToLong(s -> {
                    RepairShop shop = shopMap.get(s.getRepairShopId());
                    int rate = shop != null ? shop.getFeeRate() : 10;
                    return s.getTotalPaymentAmount() * rate / 100;
                })
                .sum();
        int pendingCount = (int) all.stream()
                .filter(s -> s.getBillingStatus() == MonthlySettlement.BillingStatus.PENDING)
                .count();

        // 인메모리 페이징
        int start = page * size;
        int end = Math.min(start + size, all.size());
        List<MonthlySettlement> pageItems = start < all.size() ? all.subList(start, end) : List.of();
        int totalPages = all.isEmpty() ? 0 : (int) Math.ceil((double) all.size() / size);

        List<CommissionBillingResponse> content = pageItems.stream()
                .map(s -> toResponse(s, shopMap.get(s.getRepairShopId())))
                .toList();

        return new CommissionBillingPageResponse(
                content, page, size, all.size(), totalPages, totalFeeAmount, pendingCount);
    }

    /** 개별 수리점 청구 발송 처리 (PENDING/OVERDUE → NOTIFIED) */
    @Transactional
    public CommissionBillingResponse notifyShop(Long settlementId) {
        MonthlySettlement settlement = monthlySettlementRepository.findById(settlementId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "정산 정보를 찾을 수 없습니다."));

        RepairShop shop = repairShopRepository.findById(settlement.getRepairShopId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "수리점을 찾을 수 없습니다."));

        int rate = shop.getFeeRate();
        long feeAmount = settlement.getTotalPaymentAmount() * rate / 100;
        String dueDate = resolveDueDate(settlement);

        settlement.markNotified(dueDate);

        eventPublisher.publishEvent(new FeeChargeRequestedEvent(
                shop.getMemberId(),
                settlement.getId(),
                settlement.getSettlementMonth(),
                feeAmount,
                dueDate
        ));

        return toResponse(settlement, shop);
    }

    /** 특정 연월 PENDING 수리점 일괄 발송 */
    @Transactional
    public List<CommissionBillingResponse> notifyAllPending(String yearMonth) {
        List<MonthlySettlement> pending = monthlySettlementRepository
                .findBySettlementMonthAndBillingStatus(
                        yearMonth, MonthlySettlement.BillingStatus.PENDING);

        List<Long> shopIds = pending.stream().map(MonthlySettlement::getRepairShopId).toList();
        Map<Long, RepairShop> shopMap = repairShopRepository.findAllById(shopIds)
                .stream()
                .collect(Collectors.toMap(RepairShop::getId, r -> r));

        pending.forEach(settlement -> {
            RepairShop shop = shopMap.get(settlement.getRepairShopId());
            if (shop == null) {
                return;
            }

            int rate = shop.getFeeRate();
            long feeAmount = settlement.getTotalPaymentAmount() * rate / 100;
            String dueDate = resolveDueDate(settlement);

            settlement.markNotified(dueDate);

            eventPublisher.publishEvent(new FeeChargeRequestedEvent(
                    shop.getMemberId(),
                    settlement.getId(),
                    settlement.getSettlementMonth(),
                    feeAmount,
                    dueDate
            ));
        });

        return pending.stream()
                .map(s -> toResponse(s, shopMap.get(s.getRepairShopId())))
                .toList();
    }

    /** 수리점 수수료율 변경 (1~100 범위) */
    @Transactional
    public void updateShopFeeRate(Long shopId, int feeRate) {
        if (feeRate < 1 || feeRate > 100) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "수수료율은 1~100 사이여야 합니다.");
        }
        RepairShop shop = repairShopRepository.findById(shopId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "수리점을 찾을 수 없습니다."));
        shop.setFeeRate(feeRate);
    }

    /** 납부 기한 변경 */
    @Transactional
    public CommissionBillingResponse updateDueDate(Long settlementId, String dueDate) {
        MonthlySettlement settlement = monthlySettlementRepository.findById(settlementId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "정산 정보를 찾을 수 없습니다."));
        settlement.updateDueDate(dueDate);

        RepairShop shop = repairShopRepository.findById(settlement.getRepairShopId()).orElse(null);
        return toResponse(settlement, shop);
    }

    private CommissionBillingResponse toResponse(MonthlySettlement s, RepairShop shop) {
        int rate = shop != null ? shop.getFeeRate() : 10;
        long feeAmount = s.getTotalPaymentAmount() * rate / 100;
        // 저장된 납부 기한이 있으면 우선 사용, 없으면 익월 5일로 계산
        String dueDate = resolveDueDate(s);
        String notifiedAt = s.getNotifiedAt() != null
                ? s.getNotifiedAt().format(NOTIFY_FMT) : null;

        return new CommissionBillingResponse(
                s.getId(),
                s.getRepairShopId(),
                shop != null ? shop.getShopName() : "(정보 없음)",
                s.getSettlementMonth(),
                s.getTotalPaymentAmount(),
                s.getOrderCount(),
                rate,
                feeAmount,
                dueDate,
                notifiedAt,
                s.getBillingStatus().name()
        );
    }

    /** "2026-06" → "2026-07-05" (익월 5일) */
    private String computeDueDate(String settlementMonth) {
        return YearMonth.parse(settlementMonth)
                .plusMonths(1)
                .atDay(5)
                .format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    private String resolveDueDate(MonthlySettlement settlement) {
        return settlement.getDueDate() != null && !settlement.getDueDate().isBlank()
                ? settlement.getDueDate()
                : computeDueDate(settlement.getSettlementMonth());
    }
}
