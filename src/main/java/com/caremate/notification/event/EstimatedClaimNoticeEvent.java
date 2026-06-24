package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

import java.util.List;

/** ESTIMATED_CLAIM_NOTICE — 정산엔진 산출 완료 시 고객 수신. */
public record EstimatedClaimNoticeEvent(
        Long recipientMemberId,
        Long repairOrderId,
        String orderNo,
        Integer expectedRefundAmount,
        List<ClaimAmount> claims
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.ESTIMATED_CLAIM_NOTICE;
    }

    public record ClaimAmount(String providerType, String providerName, Integer expectedAmount) {}
}
