package com.caremate.audit.dto;

import com.caremate.audit.entity.IntegrityStatus;
import com.caremate.audit.entity.PaymentIntegrityLog;

import java.time.LocalDateTime;

public record PaymentIntegrityLogResponse(
        String id,
        Long paymentId,
        Long repairOrderId,
        Long memberId,
        int totalPaidAmount,
        String paymentMethod,
        String pgReceiptUrl,
        LocalDateTime paidAt,
        String expectedHash,
        String verifiedHash,
        IntegrityStatus status,
        LocalDateTime scannedAt,
        LocalDateTime verifiedAt
) {
    public static PaymentIntegrityLogResponse from(PaymentIntegrityLog log) {
        return new PaymentIntegrityLogResponse(
                log.getId(),
                log.getPaymentId(),
                log.getRepairOrderId(),
                log.getMemberId(),
                log.getTotalPaidAmount(),
                log.getPaymentMethod(),
                log.getPgReceiptUrl(),
                log.getPaidAt(),
                log.getExpectedHash(),
                log.getVerifiedHash(),
                log.getStatus(),
                log.getScannedAt(),
                log.getVerifiedAt()
        );
    }
}
