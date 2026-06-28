package com.caremate.insurance.controller;

import com.caremate.global.response.ApiResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.caremate.insurance.dto.PolicyCreateRequest;
import com.caremate.insurance.dto.PolicyResponse;
import com.caremate.insurance.dto.PolicyUpdateRequest;
import com.caremate.insurance.service.MemberInsurancePolicyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customer/insurance-policies")
@RequiredArgsConstructor
public class CustomerInsurancePolicyController {

    private final MemberInsurancePolicyService policyService;

    @GetMapping
    public ApiResponse<List<PolicyResponse>> list(@AuthenticationPrincipal Long memberId) {
        return ApiResponse.success(policyService.findAll(memberId));
    }

    @GetMapping("/{policyId}")
    public ApiResponse<PolicyResponse> detail(@AuthenticationPrincipal Long memberId,
                                              @PathVariable Long policyId) {
        return ApiResponse.success(policyService.findOne(memberId, policyId));
    }

    @PostMapping
    public ApiResponse<PolicyResponse> create(@AuthenticationPrincipal Long memberId,
                                              @RequestBody @Valid PolicyCreateRequest request) {
        return ApiResponse.success(policyService.create(memberId, request));
    }

    @PutMapping("/{policyId}")
    public ApiResponse<PolicyResponse> update(@AuthenticationPrincipal Long memberId,
                                              @PathVariable Long policyId,
                                              @RequestBody @Valid PolicyUpdateRequest request) {
        return ApiResponse.success(policyService.update(memberId, policyId, request));
    }

    @DeleteMapping("/{policyId}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal Long memberId,
                                    @PathVariable Long policyId) {
        policyService.delete(memberId, policyId);
        return ApiResponse.success();
    }
}
