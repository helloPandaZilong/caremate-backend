package com.caremate.shop.dto;

import com.caremate.shop.entity.RepairShop;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class RepairShopResponse {
    private Long id;
    private String shopName;
    private String address;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private String phone;
    private BigDecimal avgRating;
    private Integer reviewCount;
    private String brands;

    public static RepairShopResponse from(RepairShop shop) {
        return RepairShopResponse.builder()
                .id(shop.getId())
                .shopName(shop.getShopName())
                .address(shop.getAddress())
                .latitude(shop.getLatitude())
                .longitude(shop.getLongitude())
                .phone(shop.getPhone())
                .avgRating(shop.getAvgRating())
                .reviewCount(shop.getReviewCount())
                .brands(shop.getBrands())
                .build();
    }
}
