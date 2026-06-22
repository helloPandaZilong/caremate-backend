package com.caremate.shop.dto;

import com.caremate.shop.entity.ShopOperatingHours;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalTime;

@Getter
@Builder
public class OperatingHoursResponse {
    private Integer dayOfWeek;
    private LocalTime openTime;
    private LocalTime closeTime;
    private Boolean isClosed;

    public static OperatingHoursResponse from(ShopOperatingHours h) {
        return OperatingHoursResponse.builder()
                .dayOfWeek(h.getDayOfWeek())
                .openTime(h.getOpenTime())
                .closeTime(h.getCloseTime())
                .isClosed(h.getIsClosed())
                .build();
    }
}
