package com.caremate.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectOrderRequest(

        @NotBlank
        @Size(min = 1, max = 500)
        String reason
) {
}
