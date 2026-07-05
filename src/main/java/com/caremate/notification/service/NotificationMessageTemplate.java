package com.caremate.notification.service;

import com.caremate.notification.event.*;
import com.caremate.notification.event.RepairImpossibleEvent;
import com.caremate.notification.event.ShopApprovedNotificationEvent;
import org.springframework.stereotype.Component;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.stream.Collectors;

/** NotificationType별 사용자 노출 메시지 생성. */
@Component
public class NotificationMessageTemplate {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final NumberFormat WON = NumberFormat.getNumberInstance(Locale.KOREA);

    public String render(NotificationEvent event) {
        if (event instanceof OrderReceivedEvent e) {
            return "A/S 접수가 완료되었습니다. 접수번호 " + e.orderNo()
                    + ", 방문예약 " + DATE_TIME.format(e.reservedVisitAt())
                    + ", 센터 " + e.shopName();
        }
        if (event instanceof OrderAcceptedEvent e) {
            return "예약이 확정되었습니다. 접수번호 " + e.orderNo()
                    + ", 방문일시 " + DATE_TIME.format(e.reservedVisitAt())
                    + ", 센터 " + e.shopName();
        }
        if (event instanceof OrderRejectedEvent e) {
            return "A/S 접수가 반려되었습니다. 접수번호 " + e.orderNo()
                    + ", 사유: " + safe(e.reason());
        }
        if (event instanceof NoShowWarningEvent e) {
            return "예약 접수번호 " + e.orderNo()
                    + " 건이 아직 수리 시작 처리되지 않았습니다. "
                    + "자동 노쇼 예정 시각: " + DATE_TIME.format(e.noShowAt());
        }
        if (event instanceof NoShowEvent e) {
            return "예약 시간에 방문이 확인되지 않아 노쇼 처리되었습니다. 접수번호 " + e.orderNo()
                    + ", 센터 " + e.shopName()
                    + ", 예약일시 " + DATE_TIME.format(e.reservedVisitAt());
        }
        if (event instanceof RepairImpossibleEvent e) {
            return "수리가 불가능한 상태로 판정되었습니다. 접수번호 " + e.orderNo()
                    + ", 사유: " + safe(e.reason());
        }
        if (event instanceof RepairStartedEvent e) {
            return "수리가 시작되었습니다. 접수번호 " + e.orderNo()
                    + ". 수리 진행 상황은 대시보드에서 확인할 수 있습니다.";
        }
        if (event instanceof ReportModifiedEvent e) {
            return "수리 리포트가 수정되었습니다. 접수번호 " + e.orderNo()
                    + ", 수정된 수리비 " + money(e.totalRepairCost()) + "원. 결제 전 내용을 확인해 주세요.";
        }
        if (event instanceof PaymentRequestedEvent e) {
            return "수리가 완료되었습니다. 총수리비 " + money(e.totalRepairCost()) + "원을 결제해 주세요. 접수번호 " + e.orderNo();
        }
        if (event instanceof PaymentCompletedEvent e) {
            return "고객 결제가 완료되었습니다. 결제금액 " + money(e.totalPaidAmount()) + "원, 접수번호 " + e.orderNo();
        }
        if (event instanceof EstimatedClaimNoticeEvent e) {
            String detail = e.claims() == null || e.claims().isEmpty()
                    ? ""
                    : " (" + e.claims().stream()
                    .map(c -> claimName(c.providerName(), c.providerType()) + " " + money(c.expectedAmount()) + "원")
                    .collect(Collectors.joining(", ")) + ")";
            return "예상 환급액은 총 " + money(e.expectedRefundAmount()) + "원입니다." + detail;
        }
        if (event instanceof ClaimRequestedEvent e) {
            return "고객이 보험 청구 패키지를 요청했습니다. 접수번호 " + e.orderNo();
        }
        if (event instanceof ClaimDispatchSuccessEvent e) {
            return "청구 패키지가 준비되었습니다. 각 보험사 채널에서 직접 제출해 주세요. 접수번호 " + e.orderNo();
        }
        if (event instanceof ClaimDispatchFailedEvent e) {
            return "청구 패키지 생성에 실패했습니다. 관리자 확인 후 재시도됩니다. 접수번호 " + e.orderNo()
                    + ", 사유: " + safe(e.failureReason());
        }
        if (event instanceof BatchCompletedEvent e) {
            return e.settlementMonth() + " 월간 매출 정산 리포트가 생성되었습니다. "
                    + "건수 " + e.orderCount() + "건, 총액 " + money(e.totalPaymentAmount()) + "원";
        }
        if (event instanceof BatchFailedEvent e) {
            return e.settlementMonth() + " 월말 정산 배치가 실패했습니다. "
                    + "사유: " + safe(e.reason());
        }
        if (event instanceof ShopSignupRequestedEvent e) {
            return "신규 수리점 가입 요청이 있습니다. "
                    + "수리점명: " + safe(e.shopName())
                    + ", 사업자번호: " + safe(e.businessNumber());
        }
        if (event instanceof ShopApprovedNotificationEvent) {
            // 수리점 승인 알림 — 수리점 담당자에게 발송, 주문 정보 없음
            return "수리점 가입 신청이 승인되었습니다. 이제 CareMate 파트너로 서비스를 이용하실 수 있습니다.";
        }
        if (event instanceof FeeChargeRequestedEvent e) {
            return e.settlementMonth() + " 수수료 납부 요청이 도착했습니다. "
                    + "청구 금액: " + money(e.feeAmount()) + "원, "
                    + "납부 기한: " + safe(e.dueDate());
        }

        if (event instanceof FeePaymentDueSoonEvent e) {
            return e.settlementMonth() + " 수수료 납부 마감이 하루 남았습니다. "
                    + "청구 금액: " + money(e.feeAmount()) + "원, "
                    + "납부 기한: " + safe(e.dueDate());
        }
        return event.type().name();
    }

    private String money(Number value) {
        return value == null ? "0" : WON.format(value);
    }

    private String safe(String text) {
        return text == null || text.isBlank() ? "미기재" : text;
    }

    private String claimName(String providerName, String providerType) {
        if (providerName != null && !providerName.isBlank()) {
            return providerName;
        }
        if (providerType != null && !providerType.isBlank()) {
            return providerType;
        }
        return "보험";
    }

}
