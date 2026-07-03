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
    private final TossPaymentsClient tossPaymentsClient;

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

        // 6. 토스페이먼츠 결제 취소 API 호출 — 응답이 CANCELED가 아니면 즉시 예외(전체 롤백)
        log.info("[결제 취소] paymentId={}, orderId={}, amount={}",
                paymentId, order.getId(), payment.getTotalPaidAmount());

        if (payment.getPaymentKey() == null) {
            // payment_key가 없는 레거시 데이터 등 — 토스 취소 호출 불가
            throw new BusinessException(ErrorCode.PG_CANCEL_FAILED, "취소할 결제 키 정보가 없습니다.");
        }
        tossPaymentsClient.cancel(payment.getPaymentKey(), "고객 요청에 의한 환불");

        // 7. insurance_claims 무효화 — CALCULATED 상태 청구 건 삭제
        //    이 시점은 연간 누적 가산 전이므로 카운터 보정 불필요
        insuranceClaimRepository.deleteAll(
                insuranceClaimRepository.findByPaymentId(paymentId));

        // 8. payments 로우 삭제 — repair_order_id UNIQUE(orders 1:1) 제약 때문에,
        //    로우를 남겨두면 재결제 시 새 Payment INSERT가 DUPLICATE_RESOURCE로 막힌다.
        //    REPAIR_DONE으로 되돌리는 이상 "재결제 가능" 상태가 설계 의도이므로 삭제가 맞다.
        //    (환불 사실 자체는 바로 아래 order_status_histories 에 남는다.)
        paymentRepository.delete(payment);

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
