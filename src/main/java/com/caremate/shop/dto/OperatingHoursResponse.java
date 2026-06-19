package com.caremate.shop.dto;

import java.util.List;

public record OperatingHoursResponse(
        List<OperatingHourItem> hours
) {
    public record OperatingHourItem(
            Integer dayOfWeek,
            String openTime,
            String closeTime,
            boolean isClosed
    ) {
    }
}
