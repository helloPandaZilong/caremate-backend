package com.caremate.payment.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 토스페이먼츠 API 실패 응답.
 * 예: { "code": "NOT_FOUND_PAYMENT_SESSION", "message": "..." }
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossErrorResponse(
        @JsonProperty("code") String code,
        @JsonProperty("message") String message
) {}
