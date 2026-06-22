package com.caremate.order.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "order_images")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderImage {

    public static final String TYPE_BEFORE_REPAIR = "BEFORE_REPAIR";
    public static final String TYPE_AFTER_REPAIR  = "AFTER_REPAIR";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "repair_order_id", nullable = false)
    private Long repairOrderId;

    @Column(name = "image_type", nullable = false, length = 20)
    private String imageType;

    @Column(name = "image_url", nullable = false, length = 500)
    private String imageUrl;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Builder
    private OrderImage(Long repairOrderId, String imageType, String imageUrl) {
        this.repairOrderId = repairOrderId;
        this.imageType = imageType;
        this.imageUrl = imageUrl;
        this.createdAt = LocalDateTime.now();
    }
}
