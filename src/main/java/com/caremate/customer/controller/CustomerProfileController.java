package com.caremate.customer.controller;

import com.caremate.global.response.ApiResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.caremate.customer.dto.CustomerProfileResponse;
import com.caremate.customer.dto.CustomerProfileUpdateRequest;
import com.caremate.customer.service.CustomerProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customer/profile")
@RequiredArgsConstructor
public class CustomerProfileController {

    private final CustomerProfileService customerProfileService;

    @GetMapping
    public ApiResponse<CustomerProfileResponse> getProfile(@AuthenticationPrincipal Long memberId) {
        return ApiResponse.success(customerProfileService.getProfile(memberId));
    }

    @PutMapping
    public ApiResponse<CustomerProfileResponse> updateProfile(
            @AuthenticationPrincipal Long memberId,
            @RequestBody @Valid CustomerProfileUpdateRequest request) {
        return ApiResponse.success(customerProfileService.updateProfile(memberId, request));
    }
}
