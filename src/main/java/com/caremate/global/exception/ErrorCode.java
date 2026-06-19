package com.caremate.global.exception;

import org.springframework.http.HttpStatus;

/**
 * API정의서 18.2 에러 코드 표 기준 (4번 모듈에서 사용하는 항목만 우선 정의).
 * ⚠️ 통합 주의: 1번이 global.exception.ErrorCode를 구축하면 전체 코드(DUPLICATE_RESOURCE,
 * PAYMENT_AMOUNT_MISMATCH 등 다른 담당자분 코드 포함)로 합쳐져야 한다.
 */
public enum ErrorCode {

    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "FORBIDDEN"),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND"),
    INVALID_STATE_TRANSITION(HttpStatus.CONFLICT, "INVALID_STATE_TRANSITION");

    private final HttpStatus status;
    private final String code;

    ErrorCode(HttpStatus status, String code) {
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}
