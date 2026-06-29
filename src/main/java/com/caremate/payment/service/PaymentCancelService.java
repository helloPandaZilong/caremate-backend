package com.caremate.payment.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.OrderStatusHistory;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.event.OrderStatusChangedEvent;
import com.caremate.order.repository.OrderStatusHistoryRepository;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.payment.dto.PaymentCancelResponse;
import com.caremate.payment.entity.Payment;
import com.caremate.payment.repository.PaymentRepository;
import com.caremate.settlement.repository.InsuranceClaimRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentCancelService {

    private final PaymentRepository paymentRepository;
    private final RepairOrderRepository repairOrderRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final InsuranceClaimRepository insuranceClaimRepository;
    private final ApplicationEventPublisher eventPublisher;

    // 환불 불가 상태 (CLAIM_REQUESTED 이후)
    private static final Set<OrderStatus> NON_CANCELABLE_STATUSES = EnumSet.of(
            OrderStatus.CLAIM_REQUESTED,
            OrderStatus.CLAIM_COMPLETED
    );

    @Transactional
    public PaymentCancelResponse cancel(Long memberId, Long paymentId) {

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (!payment.getMemberId().equals(memberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        RepairOrder order = repairOrderRepository.findById(payment.getRepairOrderId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (NON_CANCELABLE_STATUSES.contains(order.getStatus())) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }

        if (order.getStatus() != OrderStatus.PAYMENT_COMPLETED) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }

        log.info("[결제 취소] paymentId={}, orderId={}, amount={}",
                paymentId, order.getId(), payment.getTotalPaidAmount());

        insuranceClaimRepository.deleteAll(
                insuranceClaimRepository.findByPaymentId(paymentId));

        payment.resetExpectedRefundAmount();
        paymentRepository.save(payment);

        // 9. repair_orders.status → REPAIR_DONE 롤백
        OrderStatus previousStatus = order.getStatus();
        order.setStatus(OrderStatus.REPAIR_DONE);
        order.setUpdatedAt(LocalDateTime.now());
        repairOrderRepository.save(order);

        orderStatusHistoryRepository.save(OrderStatusHistory.builder()
                .repairOrderId(order.getId())
                .previousStatus(previousStatus)
                .changedStatus(OrderStatus.REPAIR_DONE)
                .changedBy(memberId)
                .note("고객 결제 취소·환불")
                .build());

        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                this, order.getId(), memberId, previousStatus, OrderStatus.REPAIR_DONE, null));

        log.info("[결제 취소 완료] paymentId={}, orderId={} → REPAIR_DONE 롤백", paymentId, order.getId());

        return PaymentCancelResponse.builder()
                .orderId(order.getId())
                .orderNo(order.getOrderNo())
                .status(OrderStatus.REPAIR_DONE.name())
                .build();
    }
}
