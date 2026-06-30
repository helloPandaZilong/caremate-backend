package com.caremate.order.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class RepairOrderCreateRequest {

    @NotNull
    private Long repairShopId;

    @NotNull
    @Size(min = 5, max = 2000)
    private String damageDescription;

    @NotNull
    private LocalDateTime reservedVisitAt;

    /** 접수에 적용할 본인 ACTIVE 보험 정책 ID (1개 이상). */
    @NotEmpty
    private List<Long> policyIds;
}
