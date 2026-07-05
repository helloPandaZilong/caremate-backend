package com.caremate.payment.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.OrderStatusHistory;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.event.OrderStatusChangedEvent;
import com.caremate.order.repository.OrderStatusHistoryRepository;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.payment.client.TossPaymentsClient;
import com.caremate.payment.client.dto.TossPaymentResponse;
import com.caremate.payment.dto.PaymentConfirmRequest;
import com.caremate.payment.dto.PaymentConfirmResponse;
import com.caremate.payment.entity.Payment;
import com.caremate.payment.repository.PaymentRepository;
import com.caremate.payment.service.port.PaymentIntegrityRecorder;
import com.caremate.repair.repository.RepairReportRepository;
import com.caremate.settlement.dto.SettlementResult;
import com.caremate.settlement.service.SettlementEngine;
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
    private final TossPaymentsClient tossPaymentsClient;
    private final PaymentIntegrityRecorder paymentIntegrityRecorder;

    /**
     * 결제 승인 콜백 — 단일 @Transactional
     * 기획서 9.5 트랜잭션 원칙 준수:
     * 0. 멱등 가드
     * 1. 토스페이먼츠 결제 승인 API 재검증 (PG 단건 재검증)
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

        // 3. 결제 금액 사전 검증 — 클라이언트가 보낸 amount와 우리 시스템의 총수리비 비교
        int totalRepairCost = repairReportRepository.findByRepairOrderId(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND))
                .getTotalRepairCost();

        if (totalRepairCost != request.getAmount()) {
            throw new BusinessException(ErrorCode.PAYMENT_AMOUNT_MISMATCH);
        }

        // 4. 토스페이먼츠 결제 승인 API 재검증 (18.9) — 클라이언트 신호만 단독 신뢰하지 않는다.
        //    토스 기준 orderId는 ready 단계에서 발급한 결제 시도 전용 tossOrderId(=request.tossOrderId)이며,
        //    repair_orders.order_no와 다르다(토스 orderId는 영구 1회용이라 재시도마다 새로 발급되므로).
        String tossOrderId = request.getTossOrderId();
        if (!tossOrderId.startsWith(order.getOrderNo() + "-")) {
            // 다른 주문에서 발급된 tossOrderId를 이 주문에 끼워 넣는 것을 방지(방어적 검증)
            log.error("[결제 승인] tossOrderId가 해당 주문 소속이 아님 — orderNo={}, tossOrderId={}",
                    order.getOrderNo(), tossOrderId);
            throw new BusinessException(ErrorCode.PAYMENT_AMOUNT_MISMATCH);
        }

        TossPaymentResponse tossResponse = tossPaymentsClient.confirm(
                request.getPaymentKey(), tossOrderId, request.getAmount());

        // 토스 응답의 orderId·금액이 우리 쪽 값과 일치하는지 서버-서버 간 이중 검증
        if (!tossOrderId.equals(tossResponse.orderId())
                || tossResponse.totalAmount() == null
                || !tossResponse.totalAmount().equals(request.getAmount())) {
            log.error("[결제 승인] 토스 응답 불일치 — tossOrderId={}, responseOrderId={}, tossAmount={}",
                    tossOrderId, tossResponse.orderId(), tossResponse.totalAmount());
            throw new BusinessException(ErrorCode.PAYMENT_AMOUNT_MISMATCH);
        }
        if (!"DONE".equals(tossResponse.status())) {
            throw new BusinessException(ErrorCode.PG_CONFIRM_FAILED,
                    "결제가 완료되지 않았습니다. (status=" + tossResponse.status() + ")");
        }

        // 5. payments 저장 — 토스 응답값(영수증 URL·paymentKey·결제수단)을 그대로 사용
        String pgReceiptUrl = (tossResponse.receipt() != null && tossResponse.receipt().url() != null)
                ? tossResponse.receipt().url()
                : "https://dashboard.tosspayments.com/payments/" + tossResponse.paymentKey();
        // 토스가 내려주는 실제 결제수단(예: "카드", "휴대폰")을 그대로 저장한다.
        // 값이 비어오는 예외 케이스에 대비해 "PG"로 폴백.
        String paymentMethod = (tossResponse.method() != null && !tossResponse.method().isBlank())
                ? tossResponse.method()
                : "PG";
        Payment payment = Payment.builder()
                .repairOrderId(orderId)
                .memberId(memberId)
                .totalPaidAmount(request.getAmount())
                .expectedRefundAmount(0)
                .paymentMethod(paymentMethod)
                .pgReceiptUrl(pgReceiptUrl)
                .paymentKey(tossResponse.paymentKey())
                .paidAt(LocalDateTime.now())
                .build();
        paymentRepository.save(payment);

        // 6. repair_orders.status → PAYMENT_COMPLETED
        OrderStatus previousStatus = order.getStatus();
        order.setStatus(OrderStatus.PAYMENT_COMPLETED);
        order.setUpdatedAt(LocalDateTime.now());
        repairOrderRepository.save(order);

        // 7. order_status_histories INSERT
        orderStatusHistoryRepository.save(OrderStatusHistory.builder()
                .repairOrderId(orderId)
                .previousStatus(previousStatus)
                .changedStatus(OrderStatus.PAYMENT_COMPLETED)
                .changedBy(memberId)
                .note("PG 결제 승인 완료")
                .build());

        // 8. SettlementEngine 호출 → insurance_claims 저장 (5번 담당)
        //    실패 시 BusinessException → 전체 롤백
        SettlementResult result;
        try {
            result = settlementEngine.execute(orderId, payment.getId());
        } catch (BusinessException e) {
            log.error("[정산 엔진 실패] orderId={}, message={}", orderId, e.getMessage());
            throw e; // 전체 롤백
        }

        // 9. payments.expected_refund_amount 갱신
        payment.updateExpectedRefundAmount(result.getTotalExpectedRefundAmount());
        paymentRepository.save(payment);

        // 10. 상태 변경 이벤트 발행 → 3번이 AFTER_COMMIT으로 알림 발송
        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                this, orderId, memberId, previousStatus, OrderStatus.PAYMENT_COMPLETED, null));

        // 11. 결제 무결성 기준선 등록 (payment_integrity_logs) — 동기 베스트에포트.
        //     실패해도 예외를 던지지 않아 결제 흐름에는 영향을 주지 않는다(어댑터에서 흡수).
        paymentIntegrityRecorder.record(payment.getId());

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
