package com.caremate.payment.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.payment.dto.PaymentReceiptResponse;
import com.caremate.payment.entity.Payment;
import com.caremate.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentReceiptService {

    private final PaymentRepository paymentRepository;
    private final RepairOrderRepository repairOrderRepository;

    @Transactional(readOnly = true)
    public PaymentReceiptResponse getReceipt(Long memberId, Long paymentId) {

        // 1. 결제 조회
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        // 2. 본인 소유 검증
        if (!payment.getMemberId().equals(memberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        // 3. 주문 조회 (orderNo 반환용)
        RepairOrder order = repairOrderRepository.findById(payment.getRepairOrderId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        return PaymentReceiptResponse.builder()
                .paymentId(payment.getId())
                .orderId(order.getId())
                .orderNo(order.getOrderNo())
                .totalPaidAmount(payment.getTotalPaidAmount())
                .expectedRefundAmount(payment.getExpectedRefundAmount())
                .paymentMethod(payment.getPaymentMethod())
                .pgReceiptUrl(payment.getPgReceiptUrl())
                .paidAt(payment.getPaidAt())
                .build();
    }
}
