package com.caremate.batch.service;

import com.caremate.batch.dto.ShopSettlementOrderItemResponse;
import com.caremate.member.repository.MemberRepository;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.payment.entity.Payment;
import com.caremate.payment.repository.PaymentRepository;
import com.caremate.shop.repository.RepairShopRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 수리점 정산 화면 — 건별(주문별) 결제 내역 조회.
 *
 * monthly_settlements 는 수리점 단위 월 집계값만 가지고 있어 건별 내역을 낼 수 없다.
 * 4번 담당 repair_orders 목록 API(GET /api/shop/orders)는 reservedVisitAt(방문 예약일)
 * 기준으로 필터링해서, payments.paidAt(결제 완료일) 기준인 정산 집계와 대상이 어긋날 수
 * 있다. 그래서 정산 화면 전용으로 payments.paidAt 기준 건별 내역을 6번(payment) 담당
 * 테이블만으로 직접 뽑는다 — 화면 상단 합계(총 매출·건수)와 항상 정합성이 보장된다.
 */
@Service
@RequiredArgsConstructor
public class MonthlySettlementOrderDetailService {

    private final PaymentRepository paymentRepository;
    private final RepairOrderRepository repairOrderRepository;
    private final MemberRepository memberRepository;
    private final RepairShopRepository repairShopRepository;

    @Transactional(readOnly = true)
    public List<ShopSettlementOrderItemResponse> getSettlementOrders(Long memberId, String settlementMonth) {

        // 1. memberId로 본인 수리점 확인
        Long repairShopId = repairShopRepository.findByMemberId(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND))
                .getId();

        // 2. 본인 수리점 + 해당 연월(paidAt 기준) 결제 목록 조회
        List<Payment> payments = paymentRepository.findByShopAndMonth(repairShopId, settlementMonth);
        if (payments.isEmpty()) {
            return List.of();
        }

        // 3. orderNo, customerName 을 N+1 없이 bulk 조회
        List<Long> orderIds = payments.stream().map(Payment::getRepairOrderId).toList();
        Map<Long, String> orderNoMap = repairOrderRepository.findAllById(orderIds).stream()
                .collect(Collectors.toMap(o -> o.getId(), o -> o.getOrderNo()));

        List<Long> memberIds = payments.stream().map(Payment::getMemberId).distinct().toList();
        Map<Long, String> customerNameMap = memberRepository.findAllById(memberIds).stream()
                .collect(Collectors.toMap(m -> m.getId(), m -> m.getName()));

        // 4. 응답 조립
        return payments.stream()
                .map(p -> ShopSettlementOrderItemResponse.builder()
                        .orderId(p.getRepairOrderId())
                        .orderNo(orderNoMap.getOrDefault(p.getRepairOrderId(), "-"))
                        .customerName(customerNameMap.getOrDefault(p.getMemberId(), "고객#" + p.getMemberId()))
                        .totalPaidAmount(p.getTotalPaidAmount())
                        .expectedRefundAmount(p.getExpectedRefundAmount())
                        .paidAt(p.getPaidAt())
                        .build())
                .toList();
    }
}
