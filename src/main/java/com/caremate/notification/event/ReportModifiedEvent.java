package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

/** 수리 리포트 수정 — REPAIR_DONE 이후 수정 시 고객에게 재알림 */
public record ReportModifiedEvent(
        Long recipientMemberId,
        Long repairOrderId,
        String orderNo,
        int totalRepairCost
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.REPORT_MODIFIED;
    }
}
