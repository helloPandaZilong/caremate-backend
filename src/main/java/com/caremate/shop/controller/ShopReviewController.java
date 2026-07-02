package com.caremate.shop.controller;

import com.caremate.global.response.ApiResponse;
import com.caremate.shop.dto.ShopReviewCreateRequest;
import com.caremate.shop.dto.ShopReviewResponse;
import com.caremate.shop.service.ShopReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class ShopReviewController {

    private final ShopReviewService shopReviewService;

    @PostMapping("/api/customer/shop-reviews")
    public ApiResponse<ShopReviewResponse> create(
            @AuthenticationPrincipal Long memberId,
            @RequestBody @Valid ShopReviewCreateRequest request) {
        return ApiResponse.success(shopReviewService.create(memberId, request));
    }

    @GetMapping("/api/repair-shops/{shopId}/reviews")
    public ApiResponse<Page<ShopReviewResponse>> list(
            @PathVariable Long shopId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(shopReviewService.findByShop(shopId, page, size));
    }

    @GetMapping("/api/customer/repair-orders/{orderId}/shop-review")
    public ApiResponse<ShopReviewResponse> findByOrder(
            @AuthenticationPrincipal Long memberId,
            @PathVariable Long orderId) {
        return ApiResponse.success(shopReviewService.findByOrder(memberId, orderId));
    }
}
