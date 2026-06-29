package com.caremate.admin.controller;

import com.caremate.admin.dto.LmsShopStatusResponse;
import com.caremate.admin.service.AdminLmsService;
import com.caremate.global.response.ApiResponse;
import com.caremate.global.response.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/lms")
@RequiredArgsConstructor
public class AdminLmsController {

    private final AdminLmsService adminLmsService;

    @GetMapping
    public ApiResponse<PageResponse<LmsShopStatusResponse>> getLmsStatus(
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.success(adminLmsService.getLmsStatus(keyword, pageable));
    }

    @DeleteMapping("/{memberId}/guides/{guideType}")
    public ResponseEntity<ApiResponse<Void>> deleteGuide(
            @PathVariable Long memberId,
            @PathVariable String guideType) {
        adminLmsService.deleteGuide(memberId, guideType);
        return ResponseEntity.ok(ApiResponse.success());
    }

    @DeleteMapping("/{memberId}/guides")
    public ResponseEntity<ApiResponse<Void>> deleteAllGuides(@PathVariable Long memberId) {
        adminLmsService.deleteAllGuides(memberId);
        return ResponseEntity.ok(ApiResponse.success());
    }
}
