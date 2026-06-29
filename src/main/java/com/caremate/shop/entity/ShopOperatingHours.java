package com.caremate.shop.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalTime;

/**
 * shop_operating_hours 테이블 (ERD 4.3)
 * UNIQUE (repair_shop_id, day_of_week)
 * 방문 예약 가능 시간대 검증, NO_SHOW 판정 기준으로 사용된다.
 */
@Entity
@Table(
        name = "shop_operating_hours",
        uniqueConstraints = @UniqueConstraint(columnNames = {"repair_shop_id", "day_of_week"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShopOperatingHours {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "repair_shop_id", nullable = false)
    private Long repairShopId;

    /** 0=일 ~ 6=토 */
    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "day_of_week", nullable = false, columnDefinition = "TINYINT")
    private Integer dayOfWeek;

    @Column(name = "open_time")
    private LocalTime openTime;

    @Column(name = "close_time")
    private LocalTime closeTime;

    @Column(name = "is_closed", nullable = false)
    @Builder.Default
    private Boolean isClosed = false;
}
