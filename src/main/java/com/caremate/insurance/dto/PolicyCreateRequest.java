package com.caremate.insurance.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Getter
@NoArgsConstructor
public class PolicyCreateRequest {

    @NotNull
    private Long insuranceProductId;

    @NotBlank
    private String policyNumber;

    @NotNull
    private LocalDate startDate;

    @NotNull
    private LocalDate endDate;

    /** 우리 서비스 가입 전 이미 사용한 청구 횟수 (선택, 기본 0) */
    @Min(0)
    private Integer priorClaimCount;

    /** 우리 서비스 가입 전 이미 사용한 청구 금액 (선택, 기본 0) */
    @Min(0)
    private Integer priorClaimedAmount;
}
