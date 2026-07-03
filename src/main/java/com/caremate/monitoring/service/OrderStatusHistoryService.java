package com.caremate.monitoring.service;

import com.caremate.monitoring.dto.OrderStatusHistoryResponse;
import com.caremate.monitoring.dto.RepairOrderStatusHistoriesResponse;
import com.caremate.monitoring.dto.TimelineMilestoneResponse;
import com.caremate.notification.support.KstDateTimes;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.*;

/** 고객 수리 진행 모니터링: 상태 이력 + 9종 타임라인 마일스톤. */
@Service
@RequiredArgsConstructor
public class OrderStatusHistoryService {

    private static final List<StatusDefinition> NORMAL_FLOW = List.of(
            new StatusDefinition("RECEIVED", "접수"),
            new StatusDefinition("ACCEPTED", "예약확정"),
            new StatusDefinition("IN_REPAIR", "수리중"),
            new StatusDefinition("REPAIR_DONE", "수리완료"),
            new StatusDefinition("PAYMENT_COMPLETED", "결제완료"),
            new StatusDefinition("CLAIM_REQUESTED", "청구요청"),
            new StatusDefinition("CLAIM_COMPLETED", "청구패키지완료")
    );

    private static final Map<String, String> TERMINAL_DISPLAY_NAMES = Map.of(
            "REJECTED", "접수반려",
            "NO_SHOW", "노쇼",
            "REPAIR_IMPOSSIBLE", "수리불가"
    );

    private final OrderStatusHistoryQueryPort queryPort;

    @Transactional(readOnly = true)
    public RepairOrderStatusHistoriesResponse getCustomerStatusHistories(Long memberId, Long orderId) {
        OrderStatusHistoryQueryPort.OrderStatusSummary summary = queryPort
                .findCustomerOrderStatusSummary(orderId, memberId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Repair order not found"));

        List<OrderStatusHistoryQueryPort.OrderStatusHistoryEntry> entries = queryPort.findHistories(orderId);
        List<OrderStatusHistoryResponse> histories = entries.stream()
                .map(e -> OrderStatusHistoryResponse.of(
                        e.id(), e.repairOrderId(), e.previousStatus(), e.changedStatus(), e.changedBy(), e.note(), e.changedAt()))
                .toList();

        return new RepairOrderStatusHistoriesResponse(
                summary.orderId(),
                summary.currentStatus(),
                buildMilestones(summary.currentStatus(), entries),
                histories
        );
    }

    private List<TimelineMilestoneResponse> buildMilestones(String currentStatus,
                                                            List<OrderStatusHistoryQueryPort.OrderStatusHistoryEntry> entries) {
        Map<String, OrderStatusHistoryQueryPort.OrderStatusHistoryEntry> reachedByStatus = new LinkedHashMap<>();
        for (OrderStatusHistoryQueryPort.OrderStatusHistoryEntry entry : entries) {
            reachedByStatus.put(entry.changedStatus(), entry);
        }

        List<TimelineMilestoneResponse> result = new ArrayList<>();
        int currentIndex = indexOfNormal(currentStatus);

        for (int i = 0; i < NORMAL_FLOW.size(); i++) {
            StatusDefinition definition = NORMAL_FLOW.get(i);
            OrderStatusHistoryQueryPort.OrderStatusHistoryEntry entry = reachedByStatus.get(definition.status());
            boolean reached = entry != null || (currentIndex >= 0 && i <= currentIndex);
            boolean current = definition.status().equals(currentStatus);
            result.add(new TimelineMilestoneResponse(
                    definition.status(),
                    definition.displayName(),
                    reached,
                    current,
                    toReachedAt(entry),
                    entry == null ? null : entry.note()
            ));
        }

        if (TERMINAL_DISPLAY_NAMES.containsKey(currentStatus)) {
            OrderStatusHistoryQueryPort.OrderStatusHistoryEntry terminal = reachedByStatus.get(currentStatus);
            result.add(new TimelineMilestoneResponse(
                    currentStatus,
                    TERMINAL_DISPLAY_NAMES.get(currentStatus),
                    true,
                    true,
                    toReachedAt(terminal),
                    terminal == null ? null : terminal.note()
            ));
        }

        return result;
    }

    private int indexOfNormal(String status) {
        for (int i = 0; i < NORMAL_FLOW.size(); i++) {
            if (NORMAL_FLOW.get(i).status().equals(status)) return i;
        }
        return -1;
    }

    private OffsetDateTime toReachedAt(OrderStatusHistoryQueryPort.OrderStatusHistoryEntry entry) {
        return entry == null ? null : KstDateTimes.toKst(entry.changedAt());
    }

    private record StatusDefinition(String status, String displayName) {}
}
