package com.caremate.settlement.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.payment.entity.Payment;
import com.caremate.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * SettlementInputPort 구현체.
 *
 * <p>- total_paid_amount: payment 도메인(6번) PaymentRepository 로 조회
 * <p>- insurance_snapshot: order 도메인(2번) RepairOrderRepository 로 조회
 *
 * <p>주의: RepairOrderRepository 는 order 도메인(2번/4번)에 존재해야 한다. 표준 JpaRepository 가정.
 * 만약 그쪽에 findById 가 되는 리포지토리가 이미 있으면 그걸 주입하면 되고,
 * 클래스명이 다르면 import 만 맞추면 된다. 없다면 order 담당에게 요청하거나
 * settlement 패키지에 읽기 전용 리포지토리를 둔다.</p>
 */
@Component
@RequiredArgsConstructor
public class SettlementInputAdapter implements SettlementInputPort {

    private final PaymentRepository paymentRepository;
    private final RepairOrderRepository repairOrderRepository;

    @Override
    public SettlementInput load(Long orderId, Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "결제 정보 없음: " + paymentId));

        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "주문 정보 없음: " + orderId));

        return new SettlementInput(
                payment.getTotalPaidAmount(),
                order.getInsuranceSnapshot()
        );
    }
}