package com.caremate.shop.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ShopReviewCreateRequest {

    @NotNull
    private Long repairOrderId;

    @NotNull
    @Min(1)
    @Max(5)
    private Integer rating;
}
