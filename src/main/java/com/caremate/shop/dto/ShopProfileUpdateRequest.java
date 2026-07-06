package com.caremate.shop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ShopProfileUpdateRequest(

        @NotBlank
        @Size(max = 100)
        String shopName,

        @NotBlank
        @Size(max = 255)
        String address,

        Double latitude,

        Double longitude,

        @NotBlank
        @Pattern(regexp = "^0\\d{1,2}-?\\d{3,4}-?\\d{4}$", message = "올바른 연락처 형식이 아닙니다.")
        String phone,

        @Size(max = 50)
        String ownerName,

        @Size(max = 50)
        String brands
) {
}
