package com.caremate.claim.service;

import com.caremate.claim.dto.ClaimMonitoringResponse;
import com.caremate.claim.repository.ClaimPackageLogRepository;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.RepairOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * GET /api/admin/claims/monitoring — 청구 패키지 생성 현황·실패율.
 *
 * 집계 기준:
 *   - 전체 청구 대상: PAYMENT_COMPLETED + CLAIM_REQUESTED + CLAIM_COMPLETED 건의 합
 *   - 완료: CLAIM_COMPLETED
 *   - 실패: CLAIM_REQUESTED 상태 + claim_package_logs 미존재 (패키지 생성 중 오류로 멈춘 건)
 *   - 대기: PAYMENT_COMPLETED (아직 고객이 원클릭 요청을 하지 않은 건)
 *   - 성공률/실패율: 완료+실패 합계 기준 (고객 미요청 건 제외)
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClaimMonitoringService {

    private static final DateTimeFormatter DT_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final RepairOrderRepository repairOrderRepository;
    private final ClaimPackageLogRepository claimPackageLogRepository;

    public ClaimMonitoringResponse getMonitoring() {

        // 1) 상태별 건수
        long completed = repairOrderRepository.countByStatus(OrderStatus.CLAIM_COMPLETED);
        long pending   = repairOrderRepository.countByStatus(OrderStatus.PAYMENT_COMPLETED);

        // 2) 실패 건 = CLAIM_REQUESTED 상태 중 claim_package_logs 미존재
        //    패키지된 orderId 를 한 번에 조회 후 Set 필터링 (N+1 방지)
        Set<Long> packagedOrderIds = new HashSet<>(
                claimPackageLogRepository.findAllPackagedOrderIds());
        List<RepairOrder> failedOrders = repairOrderRepository.findAllClaimRequestedOrders()
                .stream()
                .filter(o -> !packagedOrderIds.contains(o.getId()))
                .toList();
        int failedCount = failedOrders.size();

        // 3) 전체 대상 = 대기 + 실패 + 완료
        int total = (int) (pending + failedCount + completed);

        // 4) 성공률 / 실패율 — 실제 시도된 건(완료 + 실패) 기준
        int processed = (int) completed + failedCount;
        double successRate = processed == 0 ? 0.0 : round((double) completed / processed * 100);
        double failureRate = processed == 0 ? 0.0 : round((double) failedCount / processed * 100);

        // 5) 실패 건 상세
        List<ClaimMonitoringResponse.FailedClaimItem> failedItems = failedOrders.stream()
                .map(o -> ClaimMonitoringResponse.FailedClaimItem.builder()
                        .orderId(o.getId())
                        .orderNo(o.getOrderNo())
                        .memberId(o.getMemberId())
                        .currentStatus(o.getStatus().name())
                        .createdAt(o.getCreatedAt().format(DT_FORMATTER))
                        .build())
                .toList();

        return ClaimMonitoringResponse.builder()
                .totalClaimTargetCount(total)
                .completedCount((int) completed)
                .failedCount(failedCount)
                .pendingCount((int) pending)
                .successRate(successRate)
                .failureRate(failureRate)
                .failedItems(failedItems)
                .build();
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
