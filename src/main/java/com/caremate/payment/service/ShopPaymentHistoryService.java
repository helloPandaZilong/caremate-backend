package com.caremate.payment.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.global.response.PageResponse;
import com.caremate.member.repository.MemberRepository;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.payment.dto.ShopPaymentHistoryItemResponse;
import com.caremate.payment.entity.Payment;
import com.caremate.payment.repository.PaymentRepository;
import com.caremate.shop.repository.RepairShopRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 수리점 전체 결제 내역 조회 (월 제약 없음, 페이징, 기간/키워드/결제수단 필터).
 *
 * MonthlySettlementOrderDetailService(특정 정산월의 증빙용 목록)와는 목적이 다르다 —
 * 이건 "정산 여부와 무관하게 지금까지의 모든 결제 이력"을 보여주는 화면이라
 * 월 필터도, 배치 스냅샷 컷오프도 걸지 않는다. 재사용 대신 별도 엔드포인트로 분리했다.
 */
@Service
@RequiredArgsConstructor
public class ShopPaymentHistoryService {

    private final PaymentRepository paymentRepository;
    private final RepairOrderRepository repairOrderRepository;
    private final MemberRepository memberRepository;
    private final RepairShopRepository repairShopRepository;

    @Transactional(readOnly = true)
    public PageResponse<ShopPaymentHistoryItemResponse> getPaymentHistory(
            Long memberId, LocalDateTime dateFrom, LocalDateTime dateTo,
            String keyword, String paymentMethod, Pageable pageable) {

        Long repairShopId = repairShopRepository.findByMemberId(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND))
                .getId();

        // 빈 문자열은 "필터 없음"과 동일하게 취급 — 쿼리의 ":param IS NULL" 조건과 맞추기 위해 null로 정규화
        String normalizedKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        String normalizedMethod = (paymentMethod == null || paymentMethod.isBlank()) ? null : paymentMethod.trim();

        Page<Payment> paymentPage = paymentRepository.findByShop(
                repairShopId, dateFrom, dateTo, normalizedKeyword, normalizedMethod, pageable);
        List<Payment> payments = paymentPage.getContent();

        List<Long> orderIds = payments.stream().map(Payment::getRepairOrderId).toList();
        Map<Long, String> orderNoMap = repairOrderRepository.findAllById(orderIds).stream()
                .collect(Collectors.toMap(o -> o.getId(), o -> o.getOrderNo()));

        List<Long> memberIds = payments.stream().map(Payment::getMemberId).distinct().toList();
        Map<Long, String> customerNameMap = memberRepository.findAllById(memberIds).stream()
                .collect(Collectors.toMap(m -> m.getId(), m -> m.getName()));

        Page<ShopPaymentHistoryItemResponse> responsePage = paymentPage.map(p ->
                ShopPaymentHistoryItemResponse.builder()
                        .orderId(p.getRepairOrderId())
                        .orderNo(orderNoMap.getOrDefault(p.getRepairOrderId(), "-"))
                        .customerName(customerNameMap.getOrDefault(p.getMemberId(), "고객#" + p.getMemberId()))
                        .totalPaidAmount(p.getTotalPaidAmount())
                        .expectedRefundAmount(p.getExpectedRefundAmount())
                        .paymentMethod(p.getPaymentMethod())
                        .paidAt(p.getPaidAt())
                        .build());

        return PageResponse.of(responsePage);
    }
}
