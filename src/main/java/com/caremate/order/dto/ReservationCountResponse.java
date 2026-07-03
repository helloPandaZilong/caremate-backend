package com.caremate.order.dto;

import java.time.LocalDateTime;

public record ReservationCountResponse(Long repairShopId, LocalDateTime reservedVisitAt, long count) {}
