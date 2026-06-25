package com.caremate.claim.controller;

import com.caremate.claim.dto.SubmissionLinkResponse;
import com.caremate.claim.service.ClaimPackageService;
import com.caremate.claim.service.ClaimPackageService2;
import com.caremate.global.response.ApiResponse;
import com.caremate.payment.service.PaymentService;
import com.caremate.settlement.dto.InsuranceClaimResponse;
import com.caremate.settlement.service.InsuranceClaimQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 기능 B,C(결제 후 조회 및 청구하기(제출 패키지(zip) 다운로드))
 *
 * 고객 API 컨트롤러.
 *
 *   GET  /api/customer/repair-orders/{orderId}/insurance-claims  예상 보험금 내역 조회
 *   POST /api/customer/repair-orders/{orderId}/claim-request      보험 제출용 서류 청구하기 + 패키지 zip 다운로드
 *   GET  /api/customer/insurance-claims/{claimId}/submission-link 제출 사이트 링크 조회
 *   GET  /api/customer/insurance-claims                           내 청구 목록 조회
 */
@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
public class InsuranceClaimController {

    private final PaymentService paymentService;

    private final ClaimPackageService2 claimPackageService;
    private final InsuranceClaimQueryService queryService;

    /**
     * 예상 보험금 내역 조회 (결제 완료 후 산출된 CALCULATED 청구들).
     */
    @GetMapping("/api/customer/repair-orders/{orderId}/insurance-claims")
    public ApiResponse<List<InsuranceClaimResponse>> getClaimsByOrder(@PathVariable Long orderId) {
        Long paymentId = paymentService.getPaymentIdByOrderId(orderId);
        return ApiResponse.success(queryService.getClaimsByPayment(paymentId));
    }

    /**
     * 청구하기 = 제출 패키지(zip) 다운로드.
     * 최초 1회: 상태 전이 + 연간 누적 가산 + 로그 기록. 이후: zip만 재생성.
     * 응답은 JSON이 아니라 zip 파일 바이트.
     */
    @PostMapping("/api/customer/repair-orders/{orderId}/claim-request")
    public ResponseEntity<Resource> requestClaim(@PathVariable Long orderId,
            @AuthenticationPrincipal Long requesterId) {

        byte[] zip = claimPackageService.requestClaimAndDownload(orderId, requesterId);

        String filename = URLEncoder.encode("청구패키지_" + orderId + ".zip", StandardCharsets.UTF_8)
                .replaceAll("\\+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename*=UTF-8''" + filename)
                .contentType(MediaType.parseMediaType("application/zip"))
                .body(new ByteArrayResource(zip));
    }

    /** 보험사 제출 사이트 링크 조회. */
    @GetMapping("/api/customer/insurance-claims/{claimId}/submission-link")
    public ApiResponse<SubmissionLinkResponse> getSubmissionLink(@PathVariable Long claimId) {
        return ApiResponse.success(queryService.getSubmissionLink(claimId));
    }
}