package com.caremate.batch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class BatchRunRequest {

    @NotBlank(message = "정산 연월은 필수입니다.")
    @Pattern(regexp = "\\d{4}-\\d{2}", message = "정산 연월 형식은 yyyy-MM 이어야 합니다.")
    private String settlementMonth;
}
