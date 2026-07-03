package com.caremate.admin.controller;

import com.caremate.admin.service.AdminShopReviewService;
import com.caremate.global.response.ApiResponse;
import com.caremate.shop.support.ShopApproval;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/shops")
@RequiredArgsConstructor
public class AdminShopController {

    private final AdminShopReviewService service;

    @GetMapping("/pending")
    public ApiResponse<List<ShopApproval.PendingShop>> pendingList() {
        return ApiResponse.success(service.getPending());
    }

    @GetMapping("/pending/{shopId}")
    public ApiResponse<ShopApproval.PendingShop> pendingDetail(@PathVariable Long shopId) {
        return ApiResponse.success(service.getPendingDetail(shopId));
    }

    // 가입 승인/반려 상태값 변동
    @PatchMapping("/{shopId}/status")
    public ResponseEntity<ApiResponse<Void>> changeStatus(@PathVariable("shopId") Long shopMemberId,
                                                           @RequestBody Map<String, String> body,
                                                           @AuthenticationPrincipal Long adminId) {
        String action = body.getOrDefault("action", "");
        if ("APPROVE".equals(action)) {
            service.approve(shopMemberId, adminId);
        } else if ("REJECT".equals(action)) {
            service.reject(shopMemberId, adminId, body.get("reason"));
        } else {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("VALIDATION_ERROR", "action은 APPROVE 또는 REJECT 여야 합니다."));
        }
        return ResponseEntity.ok(ApiResponse.success());
    }
}
