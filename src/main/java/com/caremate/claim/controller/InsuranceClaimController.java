package com.caremate.claim.controller;

import com.caremate.claim.dto.SubmissionLinkResponse;
import com.caremate.claim.service.ClaimPackageService;
import com.caremate.global.response.ApiResponse;
import com.caremate.payment.service.PaymentService;
import com.caremate.settlement.dto.ClaimEstimateResponse;
import com.caremate.settlement.dto.InsuranceClaimResponse;
import com.caremate.settlement.service.InsuranceClaimQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 기능 B,C(결제 후 조회 및 청구하기(제출 패키지(zip) 다운로드))
 *
 * 고객 API 컨트롤러.
 *
 *   GET  /api/customer/repair-orders/{orderId}/insurance-claims   결제 후 예상 보험금 내역 조회
 *   POST /api/customer/repair-orders/{orderId}/claim-request      결제 후 보험 제출용 서류 청구하기 + 패키지 zip 다운로드
 *   **미사용 GET  /api/customer/insurance-claims/{claimId}/submission-link 결제 후 제출 사이트 링크 조회
 *
 *   GET /api/customer/insurance-claims?page=0&size=20 내 청구 내역 목록
 */
@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
public class InsuranceClaimController {

    private final PaymentService paymentService;

    private final ClaimPackageService claimPackageService;
    private final InsuranceClaimQueryService insuranceClaimQueryService;

    /**
     * 결제 후 예상 보험금 내역 조회 (결제 완료 후 산출된 CALCULATED 청구들).
     * 보험 상품 정보 + 제출 링크 + 청구 상태(status) 를 함께 내려,
     * 화면이 제출 버튼 활성/비활성과 보험사별 표시를 구성할 수 있게 함.
     */
    @GetMapping("/api/customer/repair-orders/{orderId}/insurance-claims")
    public ApiResponse<List<ClaimEstimateResponse>> getClaimsByOrder(@PathVariable Long orderId) {
        Long paymentId = paymentService.getPaymentIdByOrderId(orderId);
        return ApiResponse.success(insuranceClaimQueryService.getClaimEstimatesByPayment(paymentId));
    }

    /**
     * 결제 후 청구하기 = 제출 패키지(zip) 다운로드.
     * 최초 1회: 상태 전이 + 연간 누적 가산 + 로그 기록. 이후: zip만 재생성.
     * 응답은 JSON이 아니라 zip 파일 바이트.
     * (프론트는 200 성공 후 위 조회 API 를 재호출해 status 로 제출버튼을 활성화함.)
     */
    @PostMapping("/api/customer/repair-orders/{orderId}/claim-request")
    public ResponseEntity<Resource> requestClaim(
            @AuthenticationPrincipal Long memberId,
            @PathVariable Long orderId) {

        byte[] zip = claimPackageService.requestClaimAndDownload(orderId, memberId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/zip"));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("보험청구패키지_" + orderId + ".zip", StandardCharsets.UTF_8)
                .build());

        return ResponseEntity.ok()
                .headers(headers)
                .body(new ByteArrayResource(zip));
    }

    /** 결제 후 보험사 제출 사이트 링크 조회. */
    @GetMapping("/api/customer/insurance-claims/{claimId}/submission-link")
    public ApiResponse<SubmissionLinkResponse> getSubmissionLink(@PathVariable Long claimId) {
        return ApiResponse.success(insuranceClaimQueryService.getSubmissionLink(claimId));
    }


    /**
     * 내 청구 내역 목록
     * GET /api/customer/insurance-claims?page=0&size=20
     */
    @GetMapping("/api/customer/insurance-claims")
    public ResponseEntity<ApiResponse<Page<InsuranceClaimResponse>>> getMyClaims(
            @AuthenticationPrincipal Long memberId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        return ResponseEntity.ok(ApiResponse.success(
                insuranceClaimQueryService.getMyClaimsPage(memberId, pageable)));
    }
}