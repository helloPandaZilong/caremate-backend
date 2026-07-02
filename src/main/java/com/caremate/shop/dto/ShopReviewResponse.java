package com.caremate.shop.dto;

import com.caremate.shop.entity.ShopReview;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ShopReviewResponse {
    private Long id;
    private Long repairOrderId;
    private Long repairShopId;
    private Integer rating;
    private LocalDateTime createdAt;

    public static ShopReviewResponse from(ShopReview review) {
        return ShopReviewResponse.builder()
                .id(review.getId())
                .repairOrderId(review.getRepairOrderId())
                .repairShopId(review.getRepairShopId())
                .rating(review.getRating())
                .createdAt(review.getCreatedAt())
                .build();
    }
}
