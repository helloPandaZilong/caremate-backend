package com.caremate.admin.controller;

import com.caremate.admin.dto.MemberSummaryResponse;
import com.caremate.admin.service.AdminAccountService;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.global.response.ApiResponse;
import com.caremate.global.response.PageResponse;
import com.caremate.member.entity.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 관리자 회원 계정 관리 API.
 *
 * 고객(CUSTOMER)과 수리점(REPAIR_SHOP) 목록 조회 및 차단/해제를 처리한다.
 * password 노출 방지를 위해 Member 엔티티 대신 MemberSummaryResponse DTO를 반환한다.
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminAccountController {

    private final AdminAccountService adminAccountService;

    /** 고객 목록 조회 — 이름 키워드 검색, 페이징 지원 */
    @GetMapping("/customers")
    public ApiResponse<PageResponse<MemberSummaryResponse>> customers(
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.success(adminAccountService.getCustomers(keyword, pageable));
    }

    /** 고객 단건 상세 조회 */
    @GetMapping("/customers/{customerId}")
    public ApiResponse<MemberSummaryResponse> customerDetail(@PathVariable Long customerId) {
        return ApiResponse.success(adminAccountService.getMember(customerId));
    }

    /** 수리점 회원 목록 조회 — 이름 키워드 검색, 페이징 지원 */
    @GetMapping("/shops/members")
    public ApiResponse<PageResponse<MemberSummaryResponse>> shops(
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.success(adminAccountService.getShops(keyword, pageable));
    }

    /** 수리점 회원 단건 상세 조회 */
    @GetMapping("/shops/members/{shopId}")
    public ApiResponse<MemberSummaryResponse> shopDetail(@PathVariable Long shopId) {
        return ApiResponse.success(adminAccountService.getMember(shopId));
    }

    /** 고객 계정 차단/해제 토글 — 대상이 CUSTOMER가 아니면 거부 */
    @PatchMapping("/customers/{customerId}/block")
    public ApiResponse<Map<String, String>> blockCustomer(
            @PathVariable Long customerId,
            @AuthenticationPrincipal Long adminId) {
        if (customerId.equals(adminId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "자기 자신의 계정은 차단할 수 없습니다.");
        }
        String status = adminAccountService.toggleBlock(customerId, Role.CUSTOMER);
        return ApiResponse.success(Map.of("status", status));
    }

    /** 수리점 계정 차단/해제 토글 — 대상이 REPAIR_SHOP이 아니면 거부 */
    @PatchMapping("/shops/{shopId}/block")
    public ApiResponse<Map<String, String>> blockShop(
            @PathVariable Long shopId,
            @AuthenticationPrincipal Long adminId) {
        if (shopId.equals(adminId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "자기 자신의 계정은 차단할 수 없습니다.");
        }
        String status = adminAccountService.toggleBlock(shopId, Role.REPAIR_SHOP);
        return ApiResponse.success(Map.of("status", status));
    }
}
