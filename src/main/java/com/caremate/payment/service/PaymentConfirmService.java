package com.caremate.payment.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.OrderStatusHistory;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.event.OrderStatusChangedEvent;
import com.caremate.order.repository.OrderStatusHistoryRepository;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.payment.dto.PaymentConfirmRequest;
import com.caremate.payment.dto.PaymentConfirmResponse;
import com.caremate.payment.entity.Payment;
import com.caremate.payment.repository.PaymentRepository;
import com.caremate.repair.repository.RepairReportRepository;
import com.caremate.settlement.engine.SettlementEngine;
import com.caremate.settlement.engine.SettlementEngineException;
import com.caremate.settlement.engine.SettlementResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentConfirmService {

    private final RepairOrderRepository repairOrderRepository;
    private final RepairReportRepository repairReportRepository;
    private final PaymentRepository paymentRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final SettlementEngine settlementEngine;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public PaymentConfirmResponse confirm(Long memberId, PaymentConfirmRequest request) {
        Long orderId = request.getOrderId();

        if (paymentRepository.existsByRepairOrderId(orderId)) {
            Payment existing = paymentRepository.findByRepairOrderId(orderId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR));
            log.info("[결제 승인] 이미 처리된 주문 — orderId={}, paymentId={}", orderId, existing.getId());
            return buildResponse(existing, List.of());
        }

        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (!order.getMemberId().equals(memberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        if (!OrderStatus.REPAIR_DONE.equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }

        int totalRepairCost = repairReportRepository.findByRepairOrderId(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND))
                .getTotalRepairCost();

        if (totalRepairCost != request.getAmount()) {
            throw new BusinessException(ErrorCode.PAYMENT_AMOUNT_MISMATCH);
        }

        String pgReceiptUrl = "https://pg-receipt.caremate.com/" + request.getPaymentKey();
        Payment payment = Payment.builder()
                .repairOrderId(orderId)
                .memberId(memberId)
                .totalPaidAmount(request.getAmount())
                .expectedRefundAmount(0)
                .paymentMethod("PG")
                .pgReceiptUrl(pgReceiptUrl)
                .paidAt(LocalDateTime.now())
                .build();
        paymentRepository.save(payment);

        String previousStatus = order.getStatus();
        order.changeStatus(OrderStatus.PAYMENT_COMPLETED);
        repairOrderRepository.save(order);

        orderStatusHistoryRepository.save(OrderStatusHistory.builder()
                .repairOrderId(orderId)
                .previousStatus(previousStatus)
                .changedStatus(OrderStatus.PAYMENT_COMPLETED)
                .changedBy(memberId)
                .note("PG 결제 승인 완료")
                .build());

        SettlementResult result;
        try {
            result = settlementEngine.execute(orderId);
        } catch (SettlementEngineException e) {
            log.error("[정산 엔진 실패] orderId={}, message={}", orderId, e.getMessage());
            throw e;
        }

        payment.updateExpectedRefundAmount(result.getTotalExpectedRefundAmount());
        paymentRepository.save(payment);

        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                this, orderId, memberId, previousStatus, OrderStatus.PAYMENT_COMPLETED, null));

        log.info("[결제 승인 완료] orderId={}, paymentId={}, expectedRefund={}",
                orderId, payment.getId(), result.getTotalExpectedRefundAmount());

        return buildResponse(payment, result.getClaimResults());
    }

    private PaymentConfirmResponse buildResponse(Payment payment, List<SettlementResult.ClaimResult> claimResults) {
        List<PaymentConfirmResponse.ClaimSummary> claims = claimResults.stream()
                .map(c -> PaymentConfirmResponse.ClaimSummary.builder()
                        .claimId(c.getClaimId())
                        .providerType(c.getClaimOrder() == 1 ? "TELECOM" : "CARD")
                        .claimOrder(c.getClaimOrder())
                        .expectedAmount(c.getExpectedAmount())
                        .build())
                .toList();

        return PaymentConfirmResponse.builder()
                .paymentId(payment.getId())
                .status(OrderStatus.PAYMENT_COMPLETED)
                .pgReceiptUrl(payment.getPgReceiptUrl())
                .expectedRefundAmount(payment.getExpectedRefundAmount())
                .claims(claims)
                .build();
    }
}
