package com.caremate.payment.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.payment.dto.PaymentReadyRequest;
import com.caremate.payment.dto.PaymentReadyResponse;
import com.caremate.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentReadyService {

    private final PaymentRepository paymentRepository;
    private final JdbcTemplate jdbcTemplate;

    @Transactional(readOnly = true)
    public PaymentReadyResponse ready(Long memberId, PaymentReadyRequest request) {
        Long orderId = request.getOrderId();

        // 1. repair_orders 조회 (4번 엔티티 미존재 → JdbcTemplate 직접 조회)
        //    - 소유자 검증: member_id 일치 확인
        //    - 상태 가드: REPAIR_DONE 상태에서만 결제 가능
        String sql = "SELECT order_no, status, member_id, " +
                     "(SELECT total_repair_cost FROM repair_reports WHERE repair_order_id = ro.id) AS total_repair_cost " +
                     "FROM repair_orders ro WHERE ro.id = ?";

        var rows = jdbcTemplate.queryForList(sql, orderId);

        if (rows.isEmpty()) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }

        var row = rows.get(0);
        String status = (String) row.get("status");
        Long orderMemberId = (Long) row.get("member_id");
        String orderNo = (String) row.get("order_no");
        Integer totalRepairCost = (Integer) row.get("total_repair_cost");

        // 2. 본인 소유 검증
        if (!orderMemberId.equals(memberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        // 3. 상태 가드 — REPAIR_DONE 상태에서만 결제 준비 가능
        if (!"REPAIR_DONE".equals(status)) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }

        // 4. 이미 결제가 존재하면 중복 결제 방지 (멱등 가드)
        if (paymentRepository.existsByRepairOrderId(orderId)) {
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE);
        }

        // 5. PG 결제 식별자 생성 (실제 PG 연동 시 PG사 SDK로 교체)
        String paymentKey = "PAY-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();

        return PaymentReadyResponse.builder()
                .orderId(orderId)
                .orderNo(orderNo)
                .paymentKey(paymentKey)
                .amount(totalRepairCost != null ? totalRepairCost : 0)
                .build();
    }
}
