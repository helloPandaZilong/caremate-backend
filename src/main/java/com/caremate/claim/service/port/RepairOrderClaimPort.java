package com.caremate.claim.service.port;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 기능 C(청구하기(제출 패키지(zip) 다운로드))
 *
 * 구현체: RepairOrderClaimAdapter (claim/service/adapter)
 *
 */
public interface RepairOrderClaimPort {

    OrderClaimContext loadForClaim(Long repairOrderId, Long requesterId);

    /** 관리자 재시도용 — 소유자 검증 없이 컨텍스트 로드 */
    OrderClaimContext loadForRetry(Long repairOrderId);

    void markClaimRequested(Long repairOrderId);

    void markClaimCompleted(Long repairOrderId);

    /**
     * 수리 항목 한 행
     *
     * repair 도메인의 RepairReport.RepairRowItem 을 그대로 실어 나르지 않고,
     * 어댑터에서 이 타입으로 한 번 변환한다. 이후 계층(context·input·템플릿)은
     * 이 타입만 공유하므로 도메인 간 결합이 어댑터 한 곳으로 제한된다.
     */
    record RepairRow(
            String item,        // 수리 항목 (예: 액정 교체)
            String part,        // 부품명 (예: LCD 패널)
            int qty,            // 수량
            int unitPrice       // 단가
    ) {
        /** 금액 = 수량 × 단가 */
        public int amount() {
            return qty * unitPrice;
        }
    }


    /**
     * 청구 패키지(수리내역서·영수증)에 필요한 모든 정보를 담는 컨텍스트.
     *
     * 출처별 구성:
     *  - 주문(repair_orders): currentStatus, orderNo, memberId, reservedVisitAt
     *  - 고객(members): customerName, customerPhone
     *  - 수리점(repair_shops): shopName, businessNumber, shopAddress, shopPhone
     *  - 리포트(repair_reports): partsCost, laborCost, totalRepairCost,
     *    troubleDescription, reportCreatedAt, repairRows
     *  - 결제(payments): paymentId, pgReceiptUrl, totalPaidAmount, paymentMethod, paidAt
     */
    record OrderClaimContext(
            // 주문
            String currentStatus,
            String orderNo,
            String customerName,        // 고객 실제 이름 (members.name)
            Long memberId,              // 알림 수신자 (고객 원클릭 시 requesterId, 재시도 시 주문 소유자)
            String customerPhone,       // 고객 연락처
            // 수리점
            String shopName,            // 수리점 상호
            String businessNumber,      // 사업자번호
            String shopAddress,         // 수리점 주소
            String shopPhone,           // 수리점 연락처
            // 주문 부가
            LocalDateTime reservedVisitAt, // 방문 일시
            // 결제 식별
            Long paymentId,
            // 리포트
            int partsCost,
            int laborCost,
            int totalRepairCost,
            String troubleDescription,
            LocalDateTime reportCreatedAt, // 수리 완료일
            List<RepairRow> repairRows,   // 수리 항목 상세
            // 결제
            String pgReceiptUrl,
            int totalPaidAmount,
            String paymentMethod,       // 결제 수단
            LocalDateTime paidAt        // 결제 일시
    ) {}
}