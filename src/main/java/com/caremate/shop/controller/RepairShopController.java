package com.caremate.shop.controller;

import com.caremate.global.response.ApiResponse;
import com.caremate.shop.dto.OperatingHoursResponse;
import com.caremate.shop.dto.RepairShopResponse;
import com.caremate.shop.service.RepairShopService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/repair-shops")
@RequiredArgsConstructor
public class RepairShopController {

    private final RepairShopService repairShopService;

    @GetMapping
    public ApiResponse<List<RepairShopResponse>> list() {
        return ApiResponse.success(repairShopService.findAllActive());
    }

    @GetMapping("/{shopId}")
    public ApiResponse<RepairShopResponse> detail(@PathVariable Long shopId) {
        return ApiResponse.success(repairShopService.findById(shopId));
    }

    @GetMapping("/{shopId}/operating-hours")
    public ApiResponse<List<OperatingHoursResponse>> operatingHours(@PathVariable Long shopId) {
        return ApiResponse.success(repairShopService.findOperatingHours(shopId));
    }
}
