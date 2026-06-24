package com.caremate.claim.controller;

import com.caremate.claim.dto.ClaimPackageResponse;
import com.caremate.claim.dto.ClaimRequestResponse;
import com.caremate.claim.dto.SubmissionLinkResponse;
import com.caremate.claim.service.ClaimPackageService;
import com.caremate.global.response.ApiResponse;
import com.caremate.settlement.dto.InsuranceClaimResponse;
import com.caremate.settlement.service.InsuranceClaimQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 기능 B(결제 후 조회 - 보험 청구용 제출 패키지 조회/다운로드)
 *
 * 정산·청구 고객 API 컨트롤러.
 *
 *   GET  /api/customer/repair-orders/{orderId}/insurance-claims  예상 보험금 내역
 *   POST /api/customer/repair-orders/{orderId}/claim-request      원클릭 청구
 *   GET  /api/customer/insurance-claims/{claimId}/package         패키지 다운로드
 *   GET  /api/customer/insurance-claims/{claimId}/submission-link 제출 링크
 *   GET  /api/customer/insurance-claims                           내 청구 목록
 */
@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')") // 고객 전용 (SecurityConfig 와 별개로 메서드 레벨 가드)
public class InsuranceClaimController {

    private final ClaimPackageService claimPackageService;
    private final InsuranceClaimQueryService queryService;

    /**
     * 예상 보험금 내역 조회 (결제 완료 후 산출된 CALCULATED 청구들).
     * NOTE: 내부적으로 orderId → paymentId 매핑이 필요하다. 현재 QueryService 는 paymentId 기준이라,
     * order→payment 매핑(RepairOrderClaimPort.findPaymentIdByOrder)을 거쳐 호출하도록 보완 필요.
     */
    @GetMapping("/api/customer/repair-orders/{orderId}/insurance-claims")
    public ApiResponse<List<InsuranceClaimResponse>> getClaimsByOrder(@PathVariable Long orderId) {
        // TODO: orderId → paymentId 변환 후 호출. 우선 paymentId 와 orderId 매핑 보완 전까지 자리만 잡음.
        Long paymentId = orderId; // FIXME: 실제로는 매핑 필요
        return ApiResponse.success(queryService.getClaimsByPayment(paymentId));
    }

    /**
     * 원클릭 청구 요청 (패키지 생성 + 제출 링크 안내).
     */
    @PostMapping("/api/customer/repair-orders/{orderId}/claim-request")
    public ApiResponse<ClaimRequestResponse> requestClaim(@PathVariable Long orderId
            /* TODO: , @AuthenticationPrincipal CustomUserDetails user */) {
        Long requesterId = 0L; // FIXME: 인증된 사용자 ID 로 교체
        return ApiResponse.success(claimPackageService.requestClaim(orderId, requesterId));
    }

    /**
     * 제출 패키지 조회/다운로드.
     * claimId 로 받지만, 패키지는 주문 1:1 이므로 내부에서 주문 기준으로 조회한다.
     * NOTE: claimId → repairOrderId 매핑 보완 필요(청구 → 결제 → 주문).
     */
//    @GetMapping("/api/customer/insurance-claims/{claimId}/package")
    @GetMapping("/api/customer/insurance-claims/{claimId}/package2")
    public ApiResponse<ClaimPackageResponse> getPackage(@PathVariable Long repairOrderId) {

        return ApiResponse.success(queryService.getPackage(repairOrderId));
    }

    // Controller 예시
    @GetMapping("/api/customer/insurance-claims/{claimId}/package")
    public ResponseEntity<byte[]> getPackage(@PathVariable Long claimId) {
        // 1. 서비스에서 PDF 데이터(byte[])를 직접 가져옴
        byte[] pdfBytes = claimPackageService.generatePdf(claimId);

        // 2. 브라우저로 PDF 파일을 즉시 다운로드 응답
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"claim_package.pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    /**
     * 보험사 제출 사이트 링크 조회.
     */
    @GetMapping("/api/customer/insurance-claims/{claimId}/submission-link")
    public ApiResponse<SubmissionLinkResponse> getSubmissionLink(@PathVariable Long claimId) {
        return ApiResponse.success(queryService.getSubmissionLink(claimId));
    }
}