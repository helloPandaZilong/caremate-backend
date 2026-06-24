package com.caremate.settlement.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.payment.entity.Payment;
import com.caremate.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 기능 1 — 결제 후 정산 엔진 트리거 + insurance_claims 산출 + expected_refund 반환.
 * PaymentRefundPort 구현체.
 *
 * Payment 엔티티에 이미 있는 updateExpectedRefundAmount(int) 를 그대로 호출.
 * @Transactional 을 붙이지 않음 — 호출자(SettlementService)가 결제 트랜잭션 안에서 부르므로
 * 영속 상태의 Payment 를 변경하면 dirty checking 으로 같은 트랜잭션에서 flush 됨.
 *
 * 메서드 시그니처가 다르면 import 와 호출부만 맞추면 됨.
 */
@Component
@RequiredArgsConstructor
public class PaymentRefundAdapter implements PaymentRefundPort {

    private final PaymentRepository paymentRepository;

    @Override
    public void updateExpectedRefund(Long paymentId, int expectedRefundAmount) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
        payment.updateExpectedRefundAmount(expectedRefundAmount);
    }
}