package com.caremate.admin.controller;

import com.caremate.admin.service.AdminInsuranceProductService;
import com.caremate.global.response.ApiResponse;
import com.caremate.insurance.dto.InsuranceProductRequest;
import com.caremate.insurance.dto.InsuranceProductResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 보험 상품(약관) CRUD REST API.
 * 기본 경로: /api/admin/insurance-products
 *
 * 권한: SecurityConfig에서 /api/admin/** 를 관리자 전용으로 설정합니다.
 * 응답 형식: ApiResponse<T> — { success, data, error }
 */
@RestController
@RequestMapping("/api/admin/insurance-products")
@RequiredArgsConstructor
public class AdminInsuranceProductController {

    private final AdminInsuranceProductService service;

    // ── 조회 ────────────────────────────────────────────────────────────────────

    /**
     * 전체 보험 상품 목록 조회
     * GET /api/admin/insurance-products
     */
    @GetMapping
    public ApiResponse<List<InsuranceProductResponse>> list() {
        return ApiResponse.success(service.list());
    }

    /**
     * 보험 상품 단건 조회
     * GET /api/admin/insurance-products/{productId}
     */
    @GetMapping("/{productId}")
    public ApiResponse<InsuranceProductResponse> findOne(@PathVariable Long productId) {
        return ApiResponse.success(service.findOne(productId));
    }

    // ── 변경 ────────────────────────────────────────────────────────────────────

    /**
     * 보험 상품 등록
     * POST /api/admin/insurance-products
     * 응답: 201 Created + { productId }
     */
    @PostMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> create(
            @Valid @RequestBody InsuranceProductRequest req) {
        Long id = service.create(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(Map.of("productId", id)));
    }

    /**
     * 보험 상품 수정
     * PUT /api/admin/insurance-products/{productId}
     */
    @PutMapping("/{productId}")
    public ApiResponse<Void> update(
            @PathVariable Long productId,
            @Valid @RequestBody InsuranceProductRequest req) {
        service.update(productId, req);
        return ApiResponse.success();
    }

    /**
     * 보험 상품 삭제
     * DELETE /api/admin/insurance-products/{productId}
     */
    @DeleteMapping("/{productId}")
    public ApiResponse<Void> delete(@PathVariable Long productId) {
        service.delete(productId);
        return ApiResponse.success();
    }
}
