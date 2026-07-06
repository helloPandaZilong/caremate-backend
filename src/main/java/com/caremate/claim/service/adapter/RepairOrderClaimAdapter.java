package com.caremate.claim.service.adapter;

import com.caremate.claim.service.port.RepairOrderClaimPort;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.member.entity.Member;
import com.caremate.member.repository.MemberRepository;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.order.entity.OrderStatusHistory;
import com.caremate.order.repository.OrderStatusHistoryRepository;
import com.caremate.payment.entity.Payment;
import com.caremate.payment.repository.PaymentRepository;
import com.caremate.repair.entity.RepairReport;
import com.caremate.repair.repository.RepairReportRepository;
import com.caremate.shop.entity.RepairShop;
import com.caremate.shop.repository.RepairShopRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 기능 C(청구하기(제출 패키지(zip) 다운로드))
 *
 * RepairOrderClaimPort 구현체.
 *
 * 청구에 필요한 주문 컨텍스트를 세 곳에서 모은다:
 *   - RepairOrder: 상태·주문번호·고객(memberId)·고장내용·방문일시
 *   - Member: 고객 실제 이름·연락처
 *   - RepairShop: 수리점 상호·사업자번호·주소·연락처
 *   - RepairReport: 부품비·공임비·총수리비·완료일
 *   - Payment: paymentId·결제금액·결제수단·결제일시·영수증
 *
 *
 * 상태 전이(CLAIM_REQUESTED/COMPLETED)는 RepairOrder 의 status 를 변경.
 *
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RepairOrderClaimAdapter implements RepairOrderClaimPort {

    private final RepairOrderRepository repairOrderRepository;
    private final OrderStatusHistoryRepository statusHistoryRepository;
    private final RepairReportRepository repairReportRepository;
    private final PaymentRepository paymentRepository;
    private final MemberRepository memberRepository;       // 추가: 고객 이름
    private final RepairShopRepository repairShopRepository; // 추가: 수리점 정보


    @Override
    public OrderClaimContext loadForClaim(Long repairOrderId, Long requesterId) {
        RepairOrder order = repairOrderRepository.findById(repairOrderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "주문 없음: " + repairOrderId));

        // 본인 소유 검증
        if (!order.getMemberId().equals(requesterId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

       return buildContext(order);
    }

    @Override
    public OrderClaimContext loadForRetry(Long repairOrderId) {
        // 관리자 재시도 — 소유자 검증 없이 loadForClaim 과 동일한 컨텍스트 로드
        return buildContext(findOrder(repairOrderId));
    }

    /** 주문 컨텍스트 조립 (loadForClaim / loadForRetry 공통). */
    private OrderClaimContext buildContext(RepairOrder order) {
        Long repairOrderId = order.getId();

        Payment payment = paymentRepository.findByRepairOrderId(repairOrderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "결제 없음: " + repairOrderId));

        RepairReport report = repairReportRepository.findByRepairOrderId(repairOrderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "리포트 없음: " + repairOrderId));

        // 고객 실제 이름 (members)
        Member customer = memberRepository.findById(order.getMemberId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "고객 없음: " + order.getMemberId()));

        // 수리점 (repair_orders.repair_shop_id 로 조회)
        RepairShop shop = repairShopRepository.findById(order.getRepairShopId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "수리점 없음: " + order.getRepairShopId()));

        // repair 도메인 RepairRowItem → 청구 도메인 RepairRow 변환 (결합은 여기서만)
        List<RepairRow> repairRows = report.getRepairRows() == null ? List.of()
                : report.getRepairRows().stream()
                  .map(r -> new RepairRow(r.getItem(), r.getPart(), r.getQty(), r.getUnitPrice()))
                  .toList();

        return new OrderClaimContext(
                order.getStatus().name(),
                order.getOrderNo(),
                customer.getName(),            // 실제 고객 이름
                order.getMemberId(),
                customer.getPhoneNumber(),           // 고객 연락처
                shop.getShopName(),            // 수리점 상호
                shop.getBusinessNumber(),      // 사업자번호
                shop.getAddress(),             // 수리점 주소
                shop.getPhone(),               // 수리점 연락처
                order.getReservedVisitAt(),    // 방문 일시
                payment.getId(),
                report.getPartsCost(),
                report.getLaborCost(),
                report.getTotalRepairCost(),
                report.getTroubleDescription(),
                report.getCreatedAt(),         // 수리 완료일
                repairRows,                    // 수리 항목 상세
                payment.getPgReceiptUrl(),
                payment.getTotalPaidAmount(),
                payment.getPaymentMethod(),    // 결제 수단
                payment.getPaidAt()            // 결제 일시
        );
    }

    private RepairOrder findOrder(Long repairOrderId) {
        return repairOrderRepository.findById(repairOrderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "주문 없음: " + repairOrderId));
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markClaimRequested(Long repairOrderId) {
        RepairOrder order = repairOrderRepository.findById(repairOrderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        // 가드: PAYMENT_COMPLETED 에서만 CLAIM_REQUESTED 로 전이 허용
        if (order.getStatus() != OrderStatus.PAYMENT_COMPLETED) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "CLAIM_REQUESTED 전이 불가. 현재=" + order.getStatus());
        }

        OrderStatus previousStatus = order.getStatus();

        order.setStatus(OrderStatus.CLAIM_REQUESTED);
        repairOrderRepository.save(order);

        statusHistoryRepository.save(OrderStatusHistory.builder()
                .repairOrderId(order.getId())
                .previousStatus(previousStatus)
                .changedStatus(OrderStatus.CLAIM_REQUESTED)
                .changedBy(order.getMemberId())
                .note("청구 패키지 요청")
                .build());

        log.info("[청구] 상태 전이 → CLAIM_REQUESTED orderId={}", repairOrderId);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markClaimCompleted(Long repairOrderId) {
        RepairOrder order = repairOrderRepository.findById(repairOrderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        // 가드: CLAIM_REQUESTED 에서만 CLAIM_COMPLETED 로 전이 허용
        if (order.getStatus() != OrderStatus.CLAIM_REQUESTED) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "CLAIM_COMPLETED 전이 불가. 현재=" + order.getStatus());
        }

        OrderStatus previousStatus = order.getStatus();

        order.setStatus(OrderStatus.CLAIM_COMPLETED);
        repairOrderRepository.save(order);

        statusHistoryRepository.save(OrderStatusHistory.builder()
                .repairOrderId(order.getId())
                .previousStatus(previousStatus)
                .changedStatus(OrderStatus.CLAIM_COMPLETED)
                .changedBy(null)
                .note("청구 패키지 생성 완료")
                .build());

        log.info("[청구] 상태 전이 → CLAIM_COMPLETED orderId={}", repairOrderId);
    }

}