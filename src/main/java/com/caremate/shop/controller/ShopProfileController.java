package com.caremate.shop.controller;

import com.caremate.global.response.ApiResponse;
import com.caremate.shop.dto.OperatingHoursResponse;
import com.caremate.shop.dto.OperatingHoursUpdateRequest;
import com.caremate.shop.dto.ShopProfileResponse;
import com.caremate.shop.dto.ShopProfileUpdateRequest;
import com.caremate.shop.service.ShopProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * GET·PUT /api/shop/profile, /api/shop/operating-hours (API정의서 6장)
 */
@RestController
@RequestMapping("/api/shop")
@RequiredArgsConstructor
@PreAuthorize("hasRole('REPAIR_SHOP')")
public class ShopProfileController {

    private final ShopProfileService shopProfileService;

    @GetMapping("/profile")
    public ApiResponse<ShopProfileResponse> getProfile() {
        return ApiResponse.success(shopProfileService.getProfile());
    }

    @PutMapping("/profile")
    public ApiResponse<ShopProfileResponse> updateProfile(@Valid @RequestBody ShopProfileUpdateRequest request) {
        return ApiResponse.success(shopProfileService.updateProfile(request));
    }

    @GetMapping("/operating-hours")
    public ApiResponse<List<OperatingHoursResponse>> getOperatingHours() {
        return ApiResponse.success(shopProfileService.getOperatingHours());
    }

    @PutMapping("/operating-hours")
    public ApiResponse<List<OperatingHoursResponse>> updateOperatingHours(
            @Valid @RequestBody OperatingHoursUpdateRequest request) {
        return ApiResponse.success(shopProfileService.updateOperatingHours(request));
    }
}
