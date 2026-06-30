package com.caremate.insurance.dto;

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
}
