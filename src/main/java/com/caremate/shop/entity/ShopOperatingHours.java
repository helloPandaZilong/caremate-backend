package com.caremate.shop.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Entity
@Table(name = "shop_operating_hours")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShopOperatingHours {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "repair_shop_id", nullable = false)
    private Long repairShopId;

    /** 0=일 ~ 6=토 */
    @Column(name = "day_of_week", nullable = false)
    private Integer dayOfWeek;

    @Column(name = "open_time")
    private LocalTime openTime;

    @Column(name = "close_time")
    private LocalTime closeTime;

    @Column(name = "is_closed", nullable = false)
    private Boolean isClosed;

    @Builder
    private ShopOperatingHours(Long repairShopId, Integer dayOfWeek,
                                LocalTime openTime, LocalTime closeTime, Boolean isClosed) {
        this.repairShopId = repairShopId;
        this.dayOfWeek = dayOfWeek;
        this.openTime = openTime;
        this.closeTime = closeTime;
        this.isClosed = isClosed;
    }
}
