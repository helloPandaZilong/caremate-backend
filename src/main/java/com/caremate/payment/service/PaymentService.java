package com.caremate.payment.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.payment.entity.Payment;
import com.caremate.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;

    // 주문ID로 결제ID 조회
    @Transactional(readOnly = true)
    public Long getPaymentIdByOrderId(Long orderId) {
        return paymentRepository.findByRepairOrderId(orderId)
                .map(Payment::getId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
    }
}