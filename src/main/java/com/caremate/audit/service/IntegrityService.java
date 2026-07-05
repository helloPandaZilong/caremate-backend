package com.caremate.audit.service;

import com.caremate.audit.dto.IntegrityVerifyResultResponse;
import com.caremate.audit.dto.PaymentIntegrityLogResponse;
import com.caremate.audit.entity.IntegrityStatus;
import com.caremate.audit.entity.PaymentIntegrityLog;
import com.caremate.audit.repository.PaymentIntegrityLogRepository;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.global.response.PageResponse;
import com.caremate.payment.entity.Payment;
import com.caremate.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

/**
 * 결제 데이터 무결성 감사 서비스.
 *
 * scanAllPayments: 전체 Payment 불변 필드를 SHA-256 해시 → MongoDB에 기준값 저장 (이미 있으면 갱신).
 * verifyAllPayments: 저장된 기준 해시와 현재 DB 값의 해시를 비교 → VERIFIED or TAMPERED.
 * getIntegrityLogs: 무결성 로그 페이징 조회.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IntegrityService {

    private final PaymentRepository paymentRepository;
    private final PaymentIntegrityLogRepository integrityLogRepository;

    /**
     * 전체 결제 스캔 — 불변 필드 해시를 기록하거나 기존 항목을 재스캔 처리.
     * 반환: 스캔된 총 건수
     */
    public int scanAllPayments() {
        List<Payment> payments = paymentRepository.findAll();
        int count = 0;

        for (Payment payment : payments) {
            try {
                String hash = computeHash(payment);
                PaymentIntegrityLog existing = integrityLogRepository
                        .findByPaymentId(payment.getId()).orElse(null);

                if (existing == null) {
                    PaymentIntegrityLog newLog = PaymentIntegrityLog.builder()
                            .paymentId(payment.getId())
                            .repairOrderId(payment.getRepairOrderId())
                            .memberId(payment.getMemberId())
                            .totalPaidAmount(payment.getTotalPaidAmount())
                            .paymentMethod(payment.getPaymentMethod())
                            .pgReceiptUrl(payment.getPgReceiptUrl())
                            .paidAt(payment.getPaidAt())
                            .expectedHash(hash)
                            .build();
                    integrityLogRepository.save(newLog);
                } else {
                    existing.rescan(hash);
                    integrityLogRepository.save(existing);
                }
                count++;
            } catch (Exception e) {
                log.warn("[Integrity] 결제 스캔 실패 paymentId={}: {}", payment.getId(), e.getMessage());
            }
        }

        log.info("[Integrity] 스캔 완료 total={}", count);
        return count;
    }

    /**
     * 단건 결제 무결성 기준선 등록/갱신 — 결제 승인 직후 자동 호출된다.
     * 기존 기준값이 없으면 신규 기록, 있으면 재스캔(rescan)으로 기준 해시를 갱신한다.
     *
     * @param paymentId 대상 결제 ID
     * @return 등록/갱신된 무결성 로그
     */
    public PaymentIntegrityLogResponse registerPayment(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "결제를 찾을 수 없습니다."));

        String hash = computeHash(payment);
        PaymentIntegrityLog existing = integrityLogRepository.findByPaymentId(paymentId).orElse(null);

        if (existing == null) {
            PaymentIntegrityLog newLog = PaymentIntegrityLog.builder()
                    .paymentId(payment.getId())
                    .repairOrderId(payment.getRepairOrderId())
                    .memberId(payment.getMemberId())
                    .totalPaidAmount(payment.getTotalPaidAmount())
                    .paymentMethod(payment.getPaymentMethod())
                    .pgReceiptUrl(payment.getPgReceiptUrl())
                    .paidAt(payment.getPaidAt())
                    .expectedHash(hash)
                    .build();
            return PaymentIntegrityLogResponse.from(integrityLogRepository.save(newLog));
        }
        existing.rescan(hash);
        return PaymentIntegrityLogResponse.from(integrityLogRepository.save(existing));
    }

    /**
     * 단건 결제 무결성 검증 — 현재 DB 값의 해시를 기준 해시와 비교해 VERIFIED/TAMPERED 판정.
     * 기준선이 아직 없는 경우(과거 결제 등)에는 먼저 기준선을 등록한다.
     *
     * @param paymentId 대상 결제 ID
     * @return 검증 결과가 반영된 무결성 로그
     */
    public PaymentIntegrityLogResponse verifyPayment(Long paymentId) {
        PaymentIntegrityLog logEntry = integrityLogRepository.findByPaymentId(paymentId).orElse(null);
        if (logEntry == null) {
            // 기준 해시가 없으면 먼저 등록(기준선 확보)
            return registerPayment(paymentId);
        }

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "결제를 찾을 수 없습니다."));

        String currentHash = computeHash(payment);
        logEntry.applyVerification(currentHash);

        if (logEntry.getStatus() == IntegrityStatus.TAMPERED) {
            log.warn("[Integrity] 위변조 감지(단건) paymentId={} expected={} current={}",
                    paymentId, logEntry.getExpectedHash(), currentHash);
        }
        return PaymentIntegrityLogResponse.from(integrityLogRepository.save(logEntry));
    }

    /**
     * 전체 무결성 검증 — 각 결제의 현재 값과 기준 해시를 비교.
     * PENDING 상태인 항목만 대상으로 하지 않고, 전체를 재검증.
     */
    public IntegrityVerifyResultResponse verifyAllPayments() {
        List<PaymentIntegrityLog> logs = integrityLogRepository.findAll();
        int total = logs.size();
        int verified = 0;
        int tampered = 0;
        int failed = 0;

        for (PaymentIntegrityLog integrityLog : logs) {
            try {
                Payment payment = paymentRepository.findById(integrityLog.getPaymentId()).orElse(null);
                if (payment == null) {
                    log.warn("[Integrity] 결제 없음 paymentId={}", integrityLog.getPaymentId());
                    failed++;
                    continue;
                }

                String currentHash = computeHash(payment);
                integrityLog.applyVerification(currentHash);
                integrityLogRepository.save(integrityLog);

                if (integrityLog.getStatus() == IntegrityStatus.VERIFIED) verified++;
                else {
                    tampered++;
                    log.warn("[Integrity] 위변조 감지 paymentId={} expected={} current={}",
                            integrityLog.getPaymentId(),
                            integrityLog.getExpectedHash(),
                            currentHash);
                }
            } catch (Exception e) {
                log.warn("[Integrity] 검증 실패 paymentId={}: {}", integrityLog.getPaymentId(), e.getMessage());
                failed++;
            }
        }

        log.info("[Integrity] 검증 완료 total={} verified={} tampered={} failed={}", total, verified, tampered, failed);
        return new IntegrityVerifyResultResponse(total, verified, tampered, failed,
                String.format("전체 %d건 중 정상 %d건, 위변조 의심 %d건, 처리 실패 %d건", total, verified, tampered, failed));
    }

    public PageResponse<PaymentIntegrityLogResponse> getIntegrityLogs(Pageable pageable) {
        return PageResponse.of(
                integrityLogRepository.findAllByOrderByScannedAtDesc(pageable)
                        .map(PaymentIntegrityLogResponse::from)
        );
    }

    public PageResponse<PaymentIntegrityLogResponse> getIntegrityLogsByStatus(IntegrityStatus status, Pageable pageable) {
        return PageResponse.of(
                integrityLogRepository.findByStatusOrderByScannedAtDesc(status, pageable)
                        .map(PaymentIntegrityLogResponse::from)
        );
    }

    public PageResponse<PaymentIntegrityLogResponse> getLogsByPaymentId(Long paymentId) {
        Optional<PaymentIntegrityLog> found = integrityLogRepository.findByPaymentId(paymentId);
        if (found.isEmpty()) {
            return PageResponse.empty();
        }
        return PageResponse.ofSingle(PaymentIntegrityLogResponse.from(found.get()));
    }

    public long getTamperedCount() {
        return integrityLogRepository.countByStatus(IntegrityStatus.TAMPERED);
    }

    /**
     * 결제 불변 필드로 SHA-256 해시 계산.
     * 대상: id, repairOrderId, memberId, totalPaidAmount, paymentMethod, pgReceiptUrl, paidAt
     */
    private String computeHash(Payment payment) {
        String input = payment.getId() + "|"
                + payment.getRepairOrderId() + "|"
                + payment.getMemberId() + "|"
                + payment.getTotalPaidAmount() + "|"
                + payment.getPaymentMethod() + "|"
                + payment.getPgReceiptUrl() + "|"
                + payment.getPaidAt();
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 알고리즘을 찾을 수 없습니다", e);
        }
    }
}
