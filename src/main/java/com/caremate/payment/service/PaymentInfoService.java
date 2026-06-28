package com.caremate.payment.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.payment.dto.PaymentInfoResponse;
import com.caremate.repair.entity.RepairReport;
import com.caremate.repair.repository.RepairReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class PaymentInfoService {

    private final RepairOrderRepository repairOrderRepository;
    private final RepairReportRepository repairReportRepository;

    private static final Set<String> PAYABLE_STATUSES = Set.of(
            OrderStatus.REPAIR_DONE,
            OrderStatus.PAYMENT_COMPLETED,
            OrderStatus.CLAIM_REQUESTED,
            OrderStatus.CLAIM_COMPLETED
    );

    @Transactional(readOnly = true)
    public PaymentInfoResponse getInfo(Long memberId, Long orderId) {

        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (!order.getMemberId().equals(memberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        if (!PAYABLE_STATUSES.contains(order.getStatus())) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }

        RepairReport report = repairReportRepository.findByRepairOrderId(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        return PaymentInfoResponse.builder()
                .orderId(orderId)
                .orderNo(order.getOrderNo())
                .totalRepairCost(report.getTotalRepairCost())
                .status(order.getStatus())
                .build();
    }
}
