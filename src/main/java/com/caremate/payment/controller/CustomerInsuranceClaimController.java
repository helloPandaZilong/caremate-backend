package com.caremate.payment.controller;

import com.caremate.global.response.ApiResponse;
import com.caremate.payment.dto.CustomerInsuranceClaimResponse;
import com.caremate.payment.service.InsuranceClaimService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController("customerInsuranceClaimController")
@RequestMapping("/api/customer/insurance-claims")
@RequiredArgsConstructor
public class CustomerInsuranceClaimController {

    private final InsuranceClaimService insuranceClaimService;

}
