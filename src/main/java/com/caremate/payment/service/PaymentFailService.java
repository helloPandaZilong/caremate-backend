package com.caremate.payment.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.payment.dto.PaymentFailRequest;
import com.caremate.payment.dto.PaymentFailResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentFailService {

    private final RepairOrderRepository repairOrderRepository;

    @Transactional(readOnly = true)
    public PaymentFailResponse fail(Long memberId, PaymentFailRequest request) {
        Long orderId = request.getOrderId();

        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (!order.getMemberId().equals(memberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        if (order.getStatus() != OrderStatus.REPAIR_DONE) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }

        log.warn("[결제 실패] orderId={}, errorCode={}, errorMessage={}",
                orderId, request.getErrorCode(), request.getErrorMessage());

        return PaymentFailResponse.builder()
                .orderId(orderId)
                .orderNo(order.getOrderNo())
                .status(order.getStatus().name())
                .build();
    }
}
