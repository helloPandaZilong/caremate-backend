package com.caremate.shop.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record OperatingHoursUpdateRequest(

        @NotEmpty
        @Valid
        List<OperatingHourItem> hours
) {
    public record OperatingHourItem(

            @NotNull
            @Min(0)
            @Max(6)
            Integer dayOfWeek,

            /** "HH:mm" 형식. isClosed=true 이면 null 허용 */
            String openTime,

            String closeTime,

            boolean isClosed
    ) {
    }
}
