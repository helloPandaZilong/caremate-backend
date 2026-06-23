package com.caremate.admin.controller;

import com.caremate.admin.service.AdminInsuranceProductService;
import com.caremate.global.response.ApiResponse;
import com.caremate.insurance.dto.InsuranceProductRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/insurance-products")
@RequiredArgsConstructor
public class AdminInsuranceProductController {

    private final AdminInsuranceProductService service;

    // 생성
    @PostMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> create(@Valid @RequestBody InsuranceProductRequest req) {
        Long id = service.create(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(Map.of("productId", id)));
    }

    // 수정
    @PutMapping("/{productId}")
    public ApiResponse<Void> update(@PathVariable Long productId, @Valid @RequestBody InsuranceProductRequest req) {
        service.update(productId, req);
        return ApiResponse.success();
    }

    // 삭제
    @DeleteMapping("/{productId}")
    public ApiResponse<Void> delete(@PathVariable Long productId) {
        service.delete(productId);
        return ApiResponse.success();
    }
}
