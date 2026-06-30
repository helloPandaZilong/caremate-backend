package com.caremate.insurance.controller;

import com.caremate.global.response.ApiResponse;
import com.caremate.insurance.dto.InsuranceProductResponse;
import com.caremate.insurance.service.InsuranceProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/insurance-products")
@RequiredArgsConstructor
public class InsuranceProductController {

    private final InsuranceProductService insuranceProductService;

    @GetMapping
    public ApiResponse<List<InsuranceProductResponse>> list(
            @RequestParam(value = "providerType", required = false) String providerType) {
        return ApiResponse.success(insuranceProductService.findAll(providerType));
    }

    @GetMapping("/{productId}")
    public ApiResponse<InsuranceProductResponse> detail(@PathVariable Long productId) {
        return ApiResponse.success(insuranceProductService.findById(productId));
    }
}
