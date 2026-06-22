package com.caremate.payment.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.payment.dto.PaymentInfoResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentInfoService {

    private final JdbcTemplate jdbcTemplate;

    @Transactional(readOnly = true)
    public PaymentInfoResponse getInfo(Long memberId, Long orderId) {

        // repair_orders + repair_reports JOIN 조회
        String sql = "SELECT ro.id, ro.order_no, ro.status, ro.member_id, " +
                     "rr.total_repair_cost " +
                     "FROM repair_orders ro " +
                     "LEFT JOIN repair_reports rr ON rr.repair_order_id = ro.id " +
                     "WHERE ro.id = ?";

        var rows = jdbcTemplate.queryForList(sql, orderId);

        if (rows.isEmpty()) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }

        var row = rows.get(0);
        Long orderMemberId = (Long) row.get("member_id");

        // 본인 소유 검증
        if (!orderMemberId.equals(memberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        String status = (String) row.get("status");

        // REPAIR_DONE 이후 상태에서만 결제 정보 조회 가능
        if (!isPayableStatus(status)) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }

        Integer totalRepairCost = (Integer) row.get("total_repair_cost");

        return PaymentInfoResponse.builder()
                .orderId(orderId)
                .orderNo((String) row.get("order_no"))
                .totalRepairCost(totalRepairCost != null ? totalRepairCost : 0)
                .status(status)
                .build();
    }

    // 결제 정보를 조회할 수 있는 상태 범위
    // REPAIR_DONE 이후(결제 전·완료·청구 단계 모두 포함)에서 조회 가능
    private boolean isPayableStatus(String status) {
        return switch (status) {
            case "REPAIR_DONE", "PAYMENT_COMPLETED", "CLAIM_REQUESTED", "CLAIM_COMPLETED" -> true;
            default -> false;
        };
    }
}
