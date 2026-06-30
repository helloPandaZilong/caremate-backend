package com.caremate.audit.service;

import com.caremate.audit.entity.AuditLog;
import com.caremate.audit.entity.AuditStatus;
import com.caremate.audit.entity.DlqEntry;
import com.caremate.audit.repository.AuditLogRepository;
import com.caremate.audit.repository.DlqEntryRepository;
import com.caremate.insurance.entity.InsuranceProduct;
import com.caremate.insurance.entity.MemberInsurancePolicy;
import com.caremate.insurance.repository.InsuranceProductRepository;
import com.caremate.insurance.repository.MemberInsurancePolicyRepository;
import com.caremate.settlement.entity.InsuranceClaim;
import com.caremate.settlement.repository.InsuranceClaimRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 청구 패키지 생성 이벤트 감사 로그 및 DLQ 항목 관리 서비스.
 *
 * recordSuccess: 성공 시 AuditLog 저장, 기존 DLQ 항목 RESOLVED 처리.
 *               REQUIRES_NEW — ClaimPackageService 주 트랜잭션과 독립 커밋.
 *
 * recordFailure: 실패 시 AuditLog 저장, DlqEntry 생성 또는 retryCount 증가.
 *               REQUIRES_NEW — 주 트랜잭션 롤백과 무관하게 항상 커밋.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final DlqEntryRepository dlqEntryRepository;
    private final InsuranceClaimRepository insuranceClaimRepository;
    private final MemberInsurancePolicyRepository memberInsurancePolicyRepository;
    private final InsuranceProductRepository insuranceProductRepository;

    /**
     * 청구 패키지 생성 성공 이벤트 기록.
     * 기존 DLQ 항목이 있으면 RESOLVED 처리.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordSuccess(Long repairOrderId, String orderNo, Long requesterId, Long paymentId) {
        String insurerInfo = resolveInsurerInfo(paymentId);

        // 기존 DLQ 항목 → RESOLVED
        int retryAttempt = 0;
        String existingDlqId = null;
        DlqEntry dlq = dlqEntryRepository.findByRepairOrderId(repairOrderId).orElse(null);
        if (dlq != null) {
            retryAttempt = dlq.getRetryCount();
            existingDlqId = dlq.getDlqId();
            dlq.markResolved();
            dlqEntryRepository.save(dlq);
        }

        AuditLog auditLog = AuditLog.builder()
                .eventId(generateEventId())
                .repairOrderId(repairOrderId)
                .orderNo(orderNo)
                .requesterId(requesterId)
                .insurerInfo(insurerInfo)
                .eventType("CLAIM_PACKAGE_GENERATE")
                .status(AuditStatus.SUCCESS)
                .dlqId(existingDlqId)
                .retryAttempt(retryAttempt)
                .payloadSummary(buildPayloadSummary(orderNo, requesterId, paymentId, null))
                .build();

        auditLogRepository.save(auditLog);
        log.info("[Audit] 성공 기록 orderId={} orderNo={} retryAttempt={}", repairOrderId, orderNo, retryAttempt);
    }

    /**
     * 청구 패키지 생성 실패 이벤트 기록.
     * repairOrderId로 기존 DLQ 항목을 조회해 retryCount 증가, 없으면 신규 생성.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(Long repairOrderId, String orderNo, Long requesterId,
                               Long paymentId, String errorCode, String errorMessage) {
        String insurerInfo = resolveInsurerInfo(paymentId);
        String payload = buildPayloadSummary(orderNo, requesterId, paymentId, errorMessage);

        // 기존 DLQ 항목 조회 또는 신규 생성
        DlqEntry dlq = dlqEntryRepository.findByRepairOrderId(repairOrderId).orElse(null);
        String dlqId;

        if (dlq == null) {
            dlqId = generateDlqId();
            DlqEntry newEntry = DlqEntry.create(dlqId, repairOrderId, orderNo, requesterId,
                    insurerInfo, errorCode, errorMessage, payload);
            dlqEntryRepository.save(newEntry);
            log.info("[Audit] 신규 DLQ 생성 dlqId={} orderId={}", dlqId, repairOrderId);
        } else {
            dlqId = dlq.getDlqId();
            dlq.markRetryFailed(errorCode, errorMessage);
            dlqEntryRepository.save(dlq);
            log.info("[Audit] DLQ 재시도 실패 기록 dlqId={} retryCount={}", dlqId, dlq.getRetryCount());
        }

        int retryAttempt = dlq == null ? 0 : dlq.getRetryCount();

        AuditLog auditLog = AuditLog.builder()
                .eventId(generateEventId())
                .repairOrderId(repairOrderId)
                .orderNo(orderNo)
                .requesterId(requesterId)
                .insurerInfo(insurerInfo)
                .eventType("CLAIM_PACKAGE_GENERATE")
                .status(AuditStatus.FAILED)
                .errorCode(errorCode)
                .dlqId(dlqId)
                .retryAttempt(retryAttempt)
                .payloadSummary(payload)
                .build();

        auditLogRepository.save(auditLog);
    }

    /** InsuranceClaim → MemberInsurancePolicy → InsuranceProduct 체인으로 보험사명 조회 */
    private String resolveInsurerInfo(Long paymentId) {
        if (paymentId == null) return "";
        try {
            List<Long> policyIds = insuranceClaimRepository.findByPaymentId(paymentId).stream()
                    .map(InsuranceClaim::getMemberInsurancePolicyId)
                    .toList();
            if (policyIds.isEmpty()) return "";

            List<Long> productIds = memberInsurancePolicyRepository.findAllById(policyIds).stream()
                    .map(MemberInsurancePolicy::getInsuranceProductId)
                    .toList();

            return insuranceProductRepository.findAllById(productIds).stream()
                    .map(InsuranceProduct::getProviderName)
                    .distinct()
                    .collect(Collectors.joining(", "));
        } catch (Exception e) {
            log.warn("[AuditService] 보험사 정보 조회 실패 paymentId={}: {}", paymentId, e.getMessage());
            return "";
        }
    }

    private String buildPayloadSummary(String orderNo, Long requesterId, Long paymentId, String errorReason) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"orderNo\":\"").append(orderNo).append("\"");
        sb.append(",\"requesterId\":").append(requesterId);
        if (paymentId != null) sb.append(",\"paymentId\":").append(paymentId);
        if (errorReason != null) {
            String truncated = errorReason.length() > 200 ? errorReason.substring(0, 200) : errorReason;
            sb.append(",\"error\":\"").append(truncated.replace("\"", "'")).append("\"");
        }
        sb.append("}");
        return sb.toString();
    }

    private String generateDlqId() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        return "DLQ-" + date + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private String generateEventId() {
        return "EVT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }
}
