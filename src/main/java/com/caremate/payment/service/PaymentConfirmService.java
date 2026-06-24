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

    /**
     * 결제 승인 콜백 — 단일 @Transactional
     * 기획서 9.5 트랜잭션 원칙 준수:
     * 0. 멱등 가드
     * 1. PG 재검증
     * 2. payments 저장
     * 3. repair_orders.status → PAYMENT_COMPLETED
     * 4. order_status_histories INSERT
     * 5. SettlementEngine 호출 (insurance_claims 저장)
     * 6. payments.expected_refund_amount 갱신
     * → 하나라도 실패 시 전체 롤백
     */
    @Transactional
    public PaymentConfirmResponse confirm(Long memberId, PaymentConfirmRequest request) {
        Long orderId = request.getOrderId();

        // 0. 멱등 가드 — 이미 결제 완료된 주문이면 기존 결과 반환
        if (paymentRepository.existsByRepairOrderId(orderId)) {
            Payment existing = paymentRepository.findByRepairOrderId(orderId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR));
            log.info("[결제 승인] 이미 처리된 주문 — orderId={}, paymentId={}", orderId, existing.getId());
            return buildResponse(existing, List.of());
        }

        // 1. repair_orders 조회 + 본인 소유 검증
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (!order.getMemberId().equals(memberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        // 2. 상태 가드 — REPAIR_DONE 상태에서만 결제 승인 가능
        if (order.getStatus() != OrderStatus.REPAIR_DONE) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }

        // 3. PG 재검증 — 총수리비와 결제 금액 일치 확인
        //    (실제 PG 연동 시 PG 단건조회 API로 교체)
        int totalRepairCost = repairReportRepository.findByRepairOrderId(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND))
                .getTotalRepairCost();

        if (totalRepairCost != request.getAmount()) {
            throw new BusinessException(ErrorCode.PAYMENT_AMOUNT_MISMATCH);
        }

        // 4. payments 저장 (PG 영수증 URL은 실제 PG 연동 시 PG 응답값으로 교체)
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

        // 5. repair_orders.status → PAYMENT_COMPLETED
        OrderStatus previousStatus = order.getStatus();
        order.setStatus(OrderStatus.PAYMENT_COMPLETED);
        order.setUpdatedAt(LocalDateTime.now());
        repairOrderRepository.save(order);

        // 6. order_status_histories INSERT
        orderStatusHistoryRepository.save(OrderStatusHistory.builder()
                .repairOrderId(orderId)
                .previousStatus(previousStatus)
                .changedStatus(OrderStatus.PAYMENT_COMPLETED)
                .changedBy(memberId)
                .note("PG 결제 승인 완료")
                .build());

        // 7. SettlementEngine 호출 → insurance_claims 저장 (5번 담당)
        //    실패 시 SettlementEngineException → 전체 롤백
        SettlementResult result;
        try {
            result = settlementEngine.execute(orderId);
        } catch (SettlementEngineException e) {
            log.error("[정산 엔진 실패] orderId={}, message={}", orderId, e.getMessage());
            throw e; // 전체 롤백
        }

        // 8. payments.expected_refund_amount 갱신
        payment.updateExpectedRefundAmount(result.getTotalExpectedRefundAmount());
        paymentRepository.save(payment);

        // 9. 상태 변경 이벤트 발행 → 3번이 AFTER_COMMIT으로 알림 발송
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
                .status(OrderStatus.PAYMENT_COMPLETED.name())
                .pgReceiptUrl(payment.getPgReceiptUrl())
                .expectedRefundAmount(payment.getExpectedRefundAmount())
                .claims(claims)
                .build();
    }
}
