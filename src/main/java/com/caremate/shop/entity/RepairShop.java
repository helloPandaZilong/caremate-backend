package com.caremate.shop.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * repair_shops 테이블 (ERD 4.2) - 13장 shop 도메인 패키지
 * - members 1:1 (role = REPAIR_SHOP)
 * - created_at 컬럼 없음 (members.created_at과 동일 취급)
 */
@Entity
@Table(name = "repair_shops")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RepairShop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "business_number", nullable = false, unique = true, length = 20)
    private String businessNumber;

    @Column(name = "shop_name", nullable = false, length = 100)
    private String shopName;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(nullable = false, precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(nullable = false, length = 20)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ShopStatus status;

    @Column(name = "avg_rating", nullable = false, precision = 3, scale = 2)
    private BigDecimal avgRating;

    @Column(name = "review_count", nullable = false)
    private Integer reviewCount;

    @Column(name = "fee_rate", nullable = false, columnDefinition = "INT NOT NULL DEFAULT 10")
    private int feeRate = 10;

    /** 취급 브랜드 — 콤마 구분 문자열 (예: "Apple,Samsung,Google") */
    @Column(name = "brands", length = 50)
    private String brands;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        this.updatedAt = LocalDateTime.now();
        if (this.avgRating == null) {
            this.avgRating = BigDecimal.ZERO;
        }
        if (this.reviewCount == null) {
            this.reviewCount = 0;
        }
    }

    public boolean isActive() {
        return ShopStatus.ACTIVE == this.status;
    }

    public void updateProfile(String shopName, String address, BigDecimal latitude,
                               BigDecimal longitude, String phone, String brands) {
        this.shopName = shopName;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.phone = phone;
        this.brands = brands;
    }

    public enum ShopStatus {
        ACTIVE, INACTIVE
    }
}
