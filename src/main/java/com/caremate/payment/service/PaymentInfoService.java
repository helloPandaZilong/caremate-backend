package com.caremate.payment.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.payment.dto.PaymentInfoResponse;
import com.caremate.payment.entity.Payment;
import com.caremate.payment.repository.PaymentRepository;
import com.caremate.repair.entity.RepairReport;
import com.caremate.repair.repository.RepairReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PaymentInfoService {

    private final RepairOrderRepository repairOrderRepository;
    private final RepairReportRepository repairReportRepository;
    private final PaymentRepository paymentRepository;

    // 결제 정보를 조회할 수 있는 상태 범위
    // REPAIR_DONE 이후(결제 전·완료·청구 단계 모두 포함)에서 조회 가능
    private static final Set<OrderStatus> PAYABLE_STATUSES = EnumSet.of(
            OrderStatus.REPAIR_DONE,
            OrderStatus.PAYMENT_COMPLETED,
            OrderStatus.CLAIM_REQUESTED,
            OrderStatus.CLAIM_COMPLETED
    );

    @Transactional(readOnly = true)
    public PaymentInfoResponse getInfo(Long memberId, Long orderId) {

        // 1. repair_orders 조회
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        // 2. 본인 소유 검증
        if (!order.getMemberId().equals(memberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        // 3. 상태 가드 — REPAIR_DONE 이후 상태에서만 결제 정보 조회 가능
        if (!PAYABLE_STATUSES.contains(order.getStatus())) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }

        // 4. 총수리비 조회 (임시 RepairReport 엔티티, 5번 정식 엔티티 공유 시 교체)
        RepairReport report = repairReportRepository.findByRepairOrderId(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        // 결제 완료 이후 상태면 paymentId 포함
        Optional<Payment> payment = paymentRepository.findByRepairOrderId(orderId);

        return PaymentInfoResponse.builder()
                .orderId(orderId)
                .orderNo(order.getOrderNo())
                .totalRepairCost(report.getTotalRepairCost())
                .status(order.getStatus().name())
                .paymentId(payment.map(Payment::getId).orElse(null))
                .partsCost(report.getPartsCost())
                .laborCost(report.getLaborCost())
                .troubleDescription(report.getTroubleDescription())
                .repairRows(report.getRepairRows())
                .build();
    }
}
