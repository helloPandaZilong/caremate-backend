package com.caremate.payment.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.payment.dto.PaymentReadyRequest;
import com.caremate.payment.dto.PaymentReadyResponse;
import com.caremate.payment.repository.PaymentRepository;
import com.caremate.repair.entity.RepairReport;
import com.caremate.repair.repository.RepairReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentReadyService {

    private final PaymentRepository paymentRepository;
    private final RepairOrderRepository repairOrderRepository;
    private final RepairReportRepository repairReportRepository;

    @Transactional(readOnly = true)
    public PaymentReadyResponse ready(Long memberId, PaymentReadyRequest request) {
        Long orderId = request.getOrderId();

        // 1. repair_orders 조회
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        // 2. 본인 소유 검증
        if (!order.getMemberId().equals(memberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        // 3. 상태 가드 — REPAIR_DONE 상태에서만 결제 준비 가능
        if (order.getStatus() != OrderStatus.REPAIR_DONE) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }

        // 4. 멱등 가드 — 이미 결제가 존재하면 중복 결제 방지
        if (paymentRepository.existsByRepairOrderId(orderId)) {
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE);
        }

        // 5. 총수리비 조회 (임시 RepairReport 엔티티, 5번 정식 엔티티 공유 시 교체)
        RepairReport report = repairReportRepository.findByRepairOrderId(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        // 6. PG 결제 식별자 생성 (실제 PG 연동 시 PG사 SDK로 교체)
        String paymentKey = "PAY-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();

        return PaymentReadyResponse.builder()
                .orderId(orderId)
                .orderNo(order.getOrderNo())
                .paymentKey(paymentKey)
                .amount(report.getTotalRepairCost())
                .build();
    }
}
