package com.caremate.settlement.service.adapter;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.payment.entity.Payment;
import com.caremate.payment.repository.PaymentRepository;
import com.caremate.settlement.service.port.SettlementInputPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 기능 A(결제 후 정산 엔진 - 입력 조회(결제금액 + 스냅샷))
 *
 * SettlementInputPort 구현체.
 *
 * total_paid_amount: PaymentRepository 로 조회.
 * insurance_snapshot: RepairOrderRepository 로 조회.
 *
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