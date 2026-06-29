package com.caremate.claim.service;

import com.caremate.claim.dto.ClaimRetryRequest;
import com.caremate.claim.dto.ClaimRetryResponse;
import com.caremate.claim.repository.ClaimPackageLogRepository;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.RepairOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * POST /api/admin/claims/packages/retry — 청구 패키지 실패 재시도.
 *
 * 기획서 11.5 규칙:
 *   - 재시도는 CLAIM_REQUESTED 상태에서만 동작
 *   - 이미 CLAIM_COMPLETED 면 멱등 무시
 *   - 연간 누적 가산은 CLAIM_COMPLETED 최초 전이 1회만
 *
 * 건별로 별도 트랜잭션(@Transactional 은 ClaimPackageService.retryClaimPackage 에 있음)으로
 * 처리하므로, 특정 건 실패가 다른 건 롤백에 영향을 주지 않는다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClaimRetryService {

    private final RepairOrderRepository repairOrderRepository;
    private final ClaimPackageLogRepository claimPackageLogRepository;
    private final ClaimPackageService claimPackageService;

    public ClaimRetryResponse retry(ClaimRetryRequest request) {

        // 재시도 대상 결정
        List<RepairOrder> targets = resolveTargets(request);

        if (targets.isEmpty()) {
            return ClaimRetryResponse.builder()
                    .totalRetryCount(0)
                    .successCount(0)
                    .failedCount(0)
                    .results(List.of())
                    .build();
        }

        // 건별 재시도 (독립 트랜잭션 — 한 건 실패가 다른 건에 영향 없음)
        List<ClaimRetryResponse.RetryResultItem> results = new ArrayList<>();
        int successCount = 0;
        int failedCount = 0;

        for (RepairOrder order : targets) {
            try {
                claimPackageService.retryClaimPackage(order.getId());
                results.add(ClaimRetryResponse.RetryResultItem.builder()
                        .orderId(order.getId())
                        .orderNo(order.getOrderNo())
                        .success(true)
                        .failReason(null)
                        .build());
                successCount++;
            } catch (Exception e) {
                log.error("[재시도 실패] orderId={} error={}", order.getId(), e.getMessage());
                results.add(ClaimRetryResponse.RetryResultItem.builder()
                        .orderId(order.getId())
                        .orderNo(order.getOrderNo())
                        .success(false)
                        .failReason(e.getMessage())
                        .build());
                failedCount++;
            }
        }

        return ClaimRetryResponse.builder()
                .totalRetryCount(targets.size())
                .successCount(successCount)
                .failedCount(failedCount)
                .results(results)
                .build();
    }

    /**
     * 재시도 대상 결정.
     * - orderIds 비어있으면: CLAIM_REQUESTED + claim_package_logs 미존재 건 전체
     * - orderIds 지정 시: 해당 건만 (상태 검증은 retryClaimPackage 에서 수행)
     */
    private List<RepairOrder> resolveTargets(ClaimRetryRequest request) {
        if (request.isRetryAll()) {
            // 패키지된 orderId 를 한 번에 조회 후 Set 필터링 (N+1 방지)
            Set<Long> packagedOrderIds = new HashSet<>(
                    claimPackageLogRepository.findAllPackagedOrderIds());
            return repairOrderRepository.findAllClaimRequestedOrders().stream()
                    .filter(o -> !packagedOrderIds.contains(o.getId()))
                    .toList();
        }

        // 특정 건만
        return request.getOrderIds().stream()
                .map(id -> repairOrderRepository.findById(id)
                        .orElseThrow(() -> new IllegalArgumentException("주문 없음: " + id)))
                .toList();
    }
}
