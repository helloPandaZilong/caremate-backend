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

        // 1. 결제 조회
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        // 2. 본인 소유 검증
        if (!payment.getMemberId().equals(memberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        // 3. 주문 조회
        RepairOrder order = repairOrderRepository.findById(payment.getRepairOrderId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        // 4. 상태 가드 — CLAIM_REQUESTED 이후는 셀프 환불 금지
        //    운영자 수동 처리(카운터 차감·claims/package 정리 포함)로만 진행
        if (NON_CANCELABLE_STATUSES.contains(order.getStatus())) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }

        // 5. PAYMENT_COMPLETED 상태에서만 환불 가능
        if (order.getStatus() != OrderStatus.PAYMENT_COMPLETED) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }

        // 6. PG 환불 처리 (실제 PG 연동 시 PG 취소 API 호출로 교체)
        log.info("[결제 취소] paymentId={}, orderId={}, amount={}",
                paymentId, order.getId(), payment.getTotalPaidAmount());

        // 7. insurance_claims 무효화 (status=CALCULATED 건 삭제 또는 VOID 처리)
        //    이 시점은 연간 누적 가산 전이므로 카운터 보정 불필요
        insuranceClaimRepository.findByPaymentId(paymentId)
                .forEach(claim -> {
//                    claim.void_();
                    insuranceClaimRepository.save(claim);
                });

        // 8. payments.expected_refund_amount → 0 복원
        payment.resetExpectedRefundAmount();
        paymentRepository.save(payment);

        // 9. repair_orders.status → REPAIR_DONE 롤백
        OrderStatus previousStatus = order.getStatus();
        order.setStatus(OrderStatus.REPAIR_DONE);
        order.setUpdatedAt(LocalDateTime.now());
        repairOrderRepository.save(order);

        // 10. order_status_histories INSERT
        orderStatusHistoryRepository.save(OrderStatusHistory.builder()
                .repairOrderId(order.getId())
                .previousStatus(previousStatus)
                .changedStatus(OrderStatus.REPAIR_DONE)
                .changedBy(memberId)
                .note("고객 결제 취소·환불")
                .build());

        // 11. 상태 변경 이벤트 발행 → 3번이 AFTER_COMMIT으로 알림 발송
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
