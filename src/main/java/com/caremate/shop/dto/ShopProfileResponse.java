package com.caremate.shop.dto;

import java.math.BigDecimal;

public record ShopProfileResponse(
        Long id,
        String businessNumber,
        String shopName,
        String address,
        BigDecimal latitude,
        BigDecimal longitude,
        String phone,
        String status
) {
}
