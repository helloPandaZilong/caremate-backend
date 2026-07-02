package com.caremate.order.controller;

import com.caremate.global.response.ApiResponse;
import com.caremate.order.dto.DiagnoseResponse;
import com.caremate.order.dto.RepairOrderCreateRequest;
import com.caremate.order.dto.RepairOrderResponse;
import com.caremate.order.dto.RepairOrderSummaryResponse;
import com.caremate.order.service.RepairOrderService;
import com.caremate.repair.service.GeminiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/customer/repair-orders")
@RequiredArgsConstructor
public class CustomerRepairOrderController {

    private final RepairOrderService repairOrderService;
    private final GeminiService geminiService;

    /**
     * 비대면 A/S 접수 — multipart.
     * - part "request" (application/json): RepairOrderCreateRequest
     * - part "images" (image/*): 다중 사진 (BEFORE_REPAIR)
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<RepairOrderResponse> create(
            @AuthenticationPrincipal Long memberId,
            @RequestPart("request") @Valid RepairOrderCreateRequest request,
            @RequestPart(value = "images", required = false) List<MultipartFile> images) {
        return ApiResponse.success(repairOrderService.create(memberId, request, images));
    }

    @GetMapping
    public ApiResponse<Page<RepairOrderSummaryResponse>> list(
            @AuthenticationPrincipal Long memberId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(repairOrderService.findMyOrders(memberId, page, size));
    }

    @GetMapping("/{orderId}")
    public ApiResponse<RepairOrderResponse> detail(
            @AuthenticationPrincipal Long memberId,
            @PathVariable Long orderId) {
        return ApiResponse.success(repairOrderService.findOne(memberId, orderId));
    }

    /**
     * 파손 사진 AI 진단 — 이미지 1장을 Gemini Vision으로 분석하여 진단 텍스트 반환.
     * POST /api/customer/repair-orders/diagnose
     */
    @PostMapping(value = "/diagnose", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<DiagnoseResponse> diagnose(
            @RequestPart("image") MultipartFile image) {
        String diagnosis = geminiService.diagnoseImage(image);
        return ApiResponse.success(new DiagnoseResponse(diagnosis));
    }

    @PostMapping("/{orderId}/cancel")
    public ApiResponse<Void> cancel(
            @AuthenticationPrincipal Long memberId,
            @PathVariable Long orderId) {
        repairOrderService.cancel(memberId, orderId);
        return ApiResponse.success();
    }
}
