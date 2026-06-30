package com.caremate.payment.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.payment.dto.PaymentReadyRequest;
import com.caremate.payment.dto.PaymentReadyResponse;
import com.caremate.payment.repository.PaymentRepository;
import com.caremate.repair.entity.RepairReport;
import com.caremate.repair.repository.RepairReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentReadyService {

    private final PaymentRepository paymentRepository;
    private final RepairOrderRepository repairOrderRepository;
    private final RepairReportRepository repairReportRepository;

    /**
     * 결제 준비 — 토스페이먼츠는 별도 서버 API 호출(ready) 없이 FE SDK가 직접 결제창을 띄우는
     * 구조이므로, 여기서는 토스 SDK(requestPayment) 호출에 필요한 정보만 생성·검증해 반환한다.
     * (18.9: ready는 서버가 결제 식별자(orderId)와 금액을 생성해 반환 → FE가 PG SDK 호출)
     */
    @Transactional(readOnly = true)
    public PaymentReadyResponse ready(Long memberId, PaymentReadyRequest request) {
        Long orderId = request.getOrderId();

        // 1. repair_orders 조회
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        // 2. 본인 소유 검증
        if (!order.getMemberId().equals(memberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        // 3. 상태 가드 — REPAIR_DONE 상태에서만 결제 준비 가능
        if (order.getStatus() != OrderStatus.REPAIR_DONE) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        }

        // 4. 멱등 가드 — 이미 결제가 존재하면 중복 결제 방지
        if (paymentRepository.existsByRepairOrderId(orderId)) {
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE);
        }

        // 5. 총수리비 조회 (임시 RepairReport 엔티티, 5번 정식 엔티티 공유 시 교체)
        RepairReport report = repairReportRepository.findByRepairOrderId(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        // 6. 토스 SDK 파라미터 생성
        //    - 토스 orderId는 승인/취소 여부와 무관하게 한 번 쓰면 영구 재사용 불가하므로,
        //      order_no를 그대로 쓰지 않고 결제 시도마다 고유한 suffix를 붙여 매번 새로 발급한다.
        //      (실패 후 재시도, 환불 후 재결제 등 동일 주문의 반복 결제 시도를 지원하기 위함)
        //    - customerKey: 회원별 고유 식별값(2~50자, 영문/숫자/-/_/./@ 허용)
        String tossOrderId = order.getOrderNo() + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        String customerKey = "CUSTOMER-" + memberId;

        return PaymentReadyResponse.builder()
                .orderId(orderId)
                .orderNo(order.getOrderNo())
                .tossOrderId(tossOrderId)
                .orderName("CareMate A/S 수리비 (" + order.getOrderNo() + ")")
                .customerKey(customerKey)
                .amount(report.getTotalRepairCost())
                .build();
    }
}
