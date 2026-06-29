package com.caremate.shop.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 4번 담당 도메인. 2번은 고객 화면용 조회만 수행.
 */
@Entity
@Table(name = "repair_shops")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RepairShop {

    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_INACTIVE = "INACTIVE";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "business_number", nullable = false, length = 20)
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

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Builder
    private RepairShop(Long memberId, String businessNumber, String shopName, String address,
                       BigDecimal latitude, BigDecimal longitude, String phone,
                       String status, LocalDateTime updatedAt) {
        this.memberId = memberId;
        this.businessNumber = businessNumber;
        this.shopName = shopName;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.phone = phone;
        this.status = status != null ? status : STATUS_INACTIVE;
        this.updatedAt = updatedAt != null ? updatedAt : LocalDateTime.now();
    }

    public boolean isActive() {
        return STATUS_ACTIVE.equals(status);
    }

    public void setStatus(String status) {
        this.status = status;
        this.updatedAt = LocalDateTime.now();
    }

    public void updateProfile(String shopName, String address, BigDecimal latitude,
                               BigDecimal longitude, String phone) {
        this.shopName = shopName;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.phone = phone;
        this.updatedAt = LocalDateTime.now();
    }
}
