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

        // 1. repair_orders 조회
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        // 2. 본인 소유 검증
        if (!order.getMemberId().equals(memberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        // 3. 상태 가드 — REPAIR_DONE 상태에서만 결제 실패 처리 가능
        //    (이미 PAYMENT_COMPLETED 이후라면 무시)
        if (order.getStatus() != OrderStatus.REPAIR_DONE) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }

        // 4. 결제 실패 로그 기록 (PG사 오류 코드·메시지)
        log.warn("[결제 실패] orderId={}, errorCode={}, errorMessage={}",
                orderId, request.getErrorCode(), request.getErrorMessage());

        // 5. 상태는 REPAIR_DONE 유지 (별도 상태 전이 없음)
        return PaymentFailResponse.builder()
                .orderId(orderId)
                .orderNo(order.getOrderNo())
                .status(order.getStatus().name())
                .build();
    }
}
