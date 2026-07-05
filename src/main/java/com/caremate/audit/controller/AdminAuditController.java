package com.caremate.audit.controller;

import com.caremate.admin.dto.LoginHistoryResponse;
import com.caremate.audit.dto.*;
import com.caremate.audit.entity.AuditStatus;
import com.caremate.audit.entity.DlqStatus;
import com.caremate.audit.entity.IntegrityStatus;
import com.caremate.audit.service.DlqService;
import com.caremate.audit.service.IntegrityService;
import com.caremate.audit.service.LoginAuditService;
import com.caremate.audit.service.SettlementAuditService;
import com.caremate.global.response.ApiResponse;
import com.caremate.global.response.PageResponse;
import com.caremate.settlement.entity.SettlementEngineLog;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 관리자 감사 로그, DLQ, 결제 무결성 감사 컨트롤러.
 * 모든 엔드포인트는 ADMIN 역할 필요 (SecurityConfig: /api/admin/** → hasRole("ADMIN")).
 */
@RestController
@RequestMapping("/api/admin/audit")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminAuditController {

    private final DlqService dlqService;
    private final IntegrityService integrityService;
    private final SettlementAuditService settlementAuditService;
    private final LoginAuditService loginAuditService;

    // ── DLQ 엔드포인트 ──────────────────────────────────────────────

    /** GET /api/admin/audit/dlq?status=PENDING&page=0&size=10 */
    @GetMapping("/dlq")
    public ResponseEntity<ApiResponse<PageResponse<DlqEntryResponse>>> getDlqList(
            @RequestParam(required = false) DlqStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        PageResponse<DlqEntryResponse> result = (status != null)
                ? dlqService.getDlqListByStatus(status, pageable)
                : dlqService.getDlqList(pageable);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /** POST /api/admin/audit/dlq/{dlqId}/retry */
    @PostMapping("/dlq/{dlqId}/retry")
    public ResponseEntity<ApiResponse<DlqEntryResponse>> retryDlqItem(@PathVariable String dlqId) {
        return ResponseEntity.ok(ApiResponse.success(dlqService.retryDlqItem(dlqId)));
    }

    /**
     * POST /api/admin/audit/dlq/retry-all
     * 비동기(@Async)로 백그라운드 실행 → 즉시 202 Accepted 반환.
     */
    @PostMapping("/dlq/retry-all")
    public ResponseEntity<ApiResponse<String>> retryAllDlqItems() {
        dlqService.retryAllPendingDlqItemsAsync();
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.success("일괄 재시도가 백그라운드에서 시작되었습니다. DLQ 목록을 새로고침하여 결과를 확인하세요."));
    }

    // ── 감사 로그 엔드포인트 ─────────────────────────────────────────

    /** GET /api/admin/audit/logs?status=FAILED&page=0&size=10 */
    @GetMapping("/logs")
    public ResponseEntity<ApiResponse<PageResponse<AuditLogResponse>>> getAuditLogs(
            @RequestParam(required = false) AuditStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        PageResponse<AuditLogResponse> result = (status != null)
                ? dlqService.getAuditLogsByStatus(status, pageable)
                : dlqService.getAuditLogs(pageable);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /** GET /api/admin/audit/dlq/count — PENDING 건수 (대시보드 뱃지용) */
    @GetMapping("/dlq/count")
    public ResponseEntity<ApiResponse<Long>> getPendingDlqCount() {
        return ResponseEntity.ok(ApiResponse.success(dlqService.getPendingDlqCount()));
    }

    // ── 결제 무결성 감사 엔드포인트 ──────────────────────────────────

    /**
     * POST /api/admin/audit/integrity/scan
     * 전체 결제 데이터 스캔 → SHA-256 기준 해시 기록 (신규/갱신).
     */
    @PostMapping("/integrity/scan")
    public ResponseEntity<ApiResponse<String>> scanPaymentIntegrity() {
        int count = integrityService.scanAllPayments();
        return ResponseEntity.ok(ApiResponse.success(
                String.format("결제 무결성 스캔 완료: %d건 기록됨", count)));
    }

    /**
     * POST /api/admin/audit/integrity/verify
     * 전체 결제 무결성 검증 — 현재 DB 값 재계산 후 기준 해시와 비교.
     */
    @PostMapping("/integrity/verify")
    public ResponseEntity<ApiResponse<IntegrityVerifyResultResponse>> verifyPaymentIntegrity() {
        return ResponseEntity.ok(ApiResponse.success(integrityService.verifyAllPayments()));
    }

    /**
     * POST /api/admin/audit/integrity/{paymentId}/verify
     * 개별 결제 무결성 검증 — 해당 결제만 현재 값과 기준 해시를 비교해 판정.
     */
    @PostMapping("/integrity/{paymentId}/verify")
    public ResponseEntity<ApiResponse<PaymentIntegrityLogResponse>> verifyOnePayment(
            @PathVariable Long paymentId) {
        return ResponseEntity.ok(ApiResponse.success(integrityService.verifyPayment(paymentId)));
    }

    /** GET /api/admin/audit/integrity/logs?paymentId=101&status=TAMPERED&page=0&size=10 */
    @GetMapping("/integrity/logs")
    public ResponseEntity<ApiResponse<PageResponse<PaymentIntegrityLogResponse>>> getIntegrityLogs(
            @RequestParam(required = false) Long paymentId,
            @RequestParam(required = false) IntegrityStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        if (paymentId != null) {
            return ResponseEntity.ok(ApiResponse.success(integrityService.getLogsByPaymentId(paymentId)));
        }
        Pageable pageable = PageRequest.of(page, size);
        PageResponse<PaymentIntegrityLogResponse> result = (status != null)
                ? integrityService.getIntegrityLogsByStatus(status, pageable)
                : integrityService.getIntegrityLogs(pageable);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /** GET /api/admin/audit/integrity/count — TAMPERED 건수 */
    @GetMapping("/integrity/count")
    public ResponseEntity<ApiResponse<Long>> getTamperedCount() {
        return ResponseEntity.ok(ApiResponse.success(integrityService.getTamperedCount()));
    }

    // ── 정산 엔진 이력 엔드포인트 ────────────────────────────────────

    /** GET /api/admin/audit/settlement-logs?repairOrderId=1001&status=FAILED&page=0&size=20 */
    @GetMapping("/settlement-logs")
    public ResponseEntity<ApiResponse<PageResponse<SettlementEngineLogResponse>>> getSettlementLogs(
            @RequestParam(required = false) Long repairOrderId,
            @RequestParam(required = false) SettlementEngineLog.LogStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        PageResponse<SettlementEngineLogResponse> result;
        if (repairOrderId != null && status != null) {
            result = settlementAuditService.getLogsByRepairOrderIdAndStatus(repairOrderId, status, pageable);
        } else if (repairOrderId != null) {
            result = settlementAuditService.getLogsByRepairOrderId(repairOrderId, pageable);
        } else if (status != null) {
            result = settlementAuditService.getLogsByStatus(status, pageable);
        } else {
            result = settlementAuditService.getLogs(pageable);
        }
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    // ── 로그인 접속 이력 엔드포인트 ──────────────────────────────────

    /**
     * GET /api/admin/audit/login-history?name=김&success=false&role=ADMIN&page=0&size=20
     * name: 이름 부분 검색 (대소문자 무시). success/role 복합 필터 지원.
     */
    @GetMapping("/login-history")
    public ResponseEntity<ApiResponse<PageResponse<LoginHistoryResponse>>> getLoginHistory(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Boolean success,
            @RequestParam(required = false) String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        boolean hasName    = name    != null && !name.isBlank();
        boolean hasSuccess = success != null;
        boolean hasRole    = role    != null && !role.isBlank();

        PageResponse<LoginHistoryResponse> result;
        if (hasName && hasSuccess && hasRole) {
            result = loginAuditService.getLogsByNameAndSuccessAndRole(name, success, role, pageable);
        } else if (hasName && hasSuccess) {
            result = loginAuditService.getLogsByNameAndSuccess(name, success, pageable);
        } else if (hasName && hasRole) {
            result = loginAuditService.getLogsByNameAndRole(name, role, pageable);
        } else if (hasName) {
            result = loginAuditService.getLogsByName(name, pageable);
        } else if (hasSuccess && hasRole) {
            result = loginAuditService.getLogsBySuccessAndRole(success, role, pageable);
        } else if (hasSuccess) {
            result = loginAuditService.getLogsBySuccess(success, pageable);
        } else if (hasRole) {
            result = loginAuditService.getLogsByRole(role, pageable);
        } else {
            result = loginAuditService.getLogs(pageable);
        }
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
