package com.caremate.claim.service.adapter;

import com.caremate.claim.service.port.RepairOrderClaimPort;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.payment.entity.Payment;
import com.caremate.payment.repository.PaymentRepository;
import com.caremate.repair.entity.RepairReport;
import com.caremate.repair.repository.RepairReportRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 기능 C(청구하기(제출 패키지(zip) 다운로드))
 *
 * RepairOrderClaimPort 구현체.
 *
 * 청구에 필요한 주문 컨텍스트를 세 곳에서 모은다:
 *
 * RepairOrder(2번): 상태·주문번호·고객(memberId)·고장내용
 * RepairReport(리포트): 부품비·공임비·총수리비
 *
 * Payment(6번): paymentId·결제금액·영수증
 *
 *
 * 상태 전이(CLAIM_REQUESTED/COMPLETED)는 RepairOrder 의 status 를 변경.
 *
 * 주의: RepairOrder·OrderStatus(2번), RepairReport(리포트 담당)는 현재 가정/임시 엔티티이며,
 * 실제 엔티티 공유 시 메서드명만 맞추면 된다. customerName 은 members(1번)에 있어
 * 우선 memberId 기반 표기로 두고 추후 보강.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RepairOrderClaimAdapter implements RepairOrderClaimPort {

    private final RepairOrderRepository repairOrderRepository;
    private final RepairReportRepository repairReportRepository;

    private final PaymentRepository paymentRepository;


    @Override
    public OrderClaimContext loadForClaim(Long repairOrderId, Long requesterId) {
        RepairOrder order = repairOrderRepository.findById(repairOrderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "주문 없음: " + repairOrderId));

        // 본인 소유 검증
        if (!order.getMemberId().equals(requesterId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        Payment payment = paymentRepository.findByRepairOrderId(repairOrderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "결제 없음: " + repairOrderId));

        RepairReport report = repairReportRepository.findByRepairOrderId(repairOrderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "리포트 없음: " + repairOrderId));

        return new OrderClaimContext(
                order.getStatus().name(),
                order.getOrderNo(),
                "고객" + order.getMemberId(),   // FIXME: members(1번)에서 실제 이름 조회
                order.getMemberId(),
                payment.getId(),
                report.getPartsCost(),
                report.getLaborCost(),
                report.getTotalRepairCost(),
                report.getTroubleDescription(),
                payment.getPgReceiptUrl(),
                payment.getTotalPaidAmount()
        );
    }

    @Override
    public OrderClaimContext loadForRetry(Long repairOrderId) {
        // 관리자 재시도 — 소유자 검증 없이 loadForClaim 과 동일한 컨텍스트 로드
        RepairOrder order = repairOrderRepository.findById(repairOrderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "주문 없음: " + repairOrderId));

        Payment payment = paymentRepository.findByRepairOrderId(repairOrderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "결제 없음: " + repairOrderId));

        RepairReport report = repairReportRepository.findByRepairOrderId(repairOrderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "리포트 없음: " + repairOrderId));

        return new OrderClaimContext(
                order.getStatus().name(),
                order.getOrderNo(),
                "고객" + order.getMemberId(),
                order.getMemberId(),
                payment.getId(),
                report.getPartsCost(),
                report.getLaborCost(),
                report.getTotalRepairCost(),
                report.getTroubleDescription(),
                payment.getPgReceiptUrl(),
                payment.getTotalPaidAmount()
        );
    }

    @Override
    public void markClaimRequested(Long repairOrderId) {
        RepairOrder order = repairOrderRepository.findById(repairOrderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
        // 가드: PAYMENT_COMPLETED 에서만 CLAIM_REQUESTED 로 전이 허용
        if (order.getStatus() != OrderStatus.PAYMENT_COMPLETED) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "CLAIM_REQUESTED 전이 불가. 현재=" + order.getStatus());
        }
        order.setStatus(OrderStatus.CLAIM_REQUESTED);
        repairOrderRepository.save(order);
        log.info("[청구] 상태 전이 → CLAIM_REQUESTED orderId={}", repairOrderId);
    }

    @Override
    public void markClaimCompleted(Long repairOrderId) {
        RepairOrder order = repairOrderRepository.findById(repairOrderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
        // 가드: CLAIM_REQUESTED 에서만 CLAIM_COMPLETED 로 전이 허용
        if (order.getStatus() != OrderStatus.CLAIM_REQUESTED) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "CLAIM_COMPLETED 전이 불가. 현재=" + order.getStatus());
        }
        order.setStatus(OrderStatus.CLAIM_COMPLETED);
        repairOrderRepository.save(order);
        log.info("[청구] 상태 전이 → CLAIM_COMPLETED orderId={}", repairOrderId);
    }

    @Override
    public Long findPaymentIdByOrder(Long repairOrderId) {
        return paymentRepository.findByRepairOrderId(repairOrderId)
                .map(Payment::getId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "결제 없음: " + repairOrderId));
    }
}