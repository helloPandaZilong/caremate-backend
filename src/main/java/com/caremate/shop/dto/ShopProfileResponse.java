package com.caremate.shop.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ShopProfileResponse(
        Long id,
        String businessNumber,
        String shopName,
        String address,
        BigDecimal latitude,
        BigDecimal longitude,
        String phone,
        String status,
        LocalDate joinedAt,
        String email,
        String ownerName,
        String brands
) {
}
