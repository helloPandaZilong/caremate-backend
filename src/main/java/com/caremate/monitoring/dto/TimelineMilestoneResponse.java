package com.caremate.monitoring.dto;

import java.time.OffsetDateTime;

/** 화면 스테퍼용 9종 상태 마일스톤. */
public record TimelineMilestoneResponse(
        String status,
        String displayName,
        boolean reached,
        boolean current,
        OffsetDateTime reachedAt,
        String note
) {}
