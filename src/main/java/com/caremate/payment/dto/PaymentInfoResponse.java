package com.caremate.payment.dto;

import com.caremate.repair.entity.RepairReport;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class PaymentInfoResponse {

    private Long orderId;           // 주문 ID
    private String orderNo;         // 주문번호 (예: CM-20260618-0042)
    private int totalRepairCost;    // 총수리비 (결제해야 할 금액)
    private String status;          // 현재 주문 상태
    private Long paymentId;         // 결제 ID (PAYMENT_COMPLETED 이후 상태일 때 포함)

    // 결제 전 명세서 표시용 — repair_reports 원본 내역 (5번 담당 엔티티)
    private int partsCost;                          // 부품비
    private int laborCost;                           // 공임비
    private String troubleDescription;                // 정비 내용
    private List<RepairReport.RepairRowItem> repairRows; // 수리 항목별 상세 [{item, part, qty, unitPrice}]
}
