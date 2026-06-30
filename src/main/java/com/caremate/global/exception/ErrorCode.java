package com.caremate.global.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "요청 값이 올바르지 않습니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "인증이 필요합니다."),
    TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "TOKEN_EXPIRED", "토큰이 만료되었습니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "FORBIDDEN", "접근 권한이 없습니다."),
    MEMBER_BLOCKED(HttpStatus.FORBIDDEN, "MEMBER_BLOCKED", "차단된 계정입니다. 관리자에게 문의하세요."),
    SHOP_NOT_APPROVED(HttpStatus.FORBIDDEN, "SHOP_NOT_APPROVED", "관리자 승인 대기 중인 수리점입니다."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "대상을 찾을 수 없습니다."),
    INVALID_STATE_TRANSITION(HttpStatus.CONFLICT, "INVALID_STATE_TRANSITION", "현재 상태에서 허용되지 않는 처리입니다."),
    DUPLICATE_RESOURCE(HttpStatus.CONFLICT, "DUPLICATE_RESOURCE", "이미 존재하는 값입니다."),
    WRONG_PASSWORD(HttpStatus.BAD_REQUEST, "WRONG_PASSWORD", "현재 비밀번호가 올바르지 않습니다."),
    PASSWORD_CONFIRM_MISMATCH(HttpStatus.BAD_REQUEST, "PASSWORD_CONFIRM_MISMATCH", "새 비밀번호와 확인 비밀번호가 일치하지 않습니다."),
    PAYMENT_AMOUNT_MISMATCH(HttpStatus.CONFLICT, "PAYMENT_AMOUNT_MISMATCH", "결제 금액이 일치하지 않습니다."),
    PG_CONFIRM_FAILED(HttpStatus.BAD_GATEWAY, "PG_CONFIRM_FAILED", "PG사 결제 승인에 실패했습니다."),
    PG_CANCEL_FAILED(HttpStatus.BAD_GATEWAY, "PG_CANCEL_FAILED", "PG사 결제 취소에 실패했습니다."),
    INSURANCE_LIMIT_EXCEEDED(HttpStatus.UNPROCESSABLE_ENTITY, "INSURANCE_LIMIT_EXCEEDED", "연간 한도/횟수를 초과했습니다."),
    PACKAGE_GENERATION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "PACKAGE_GENERATION_FAILED", "청구 패키지 생성에 실패했습니다."),
    SOCIAL_LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "SOCIAL_LOGIN_FAILED", "소셜 로그인 처리 중 오류가 발생했습니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "서버 오류가 발생했습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;

    ErrorCode(HttpStatus status, String code, String message) {
        this.status = status;
        this.code = code;
        this.message = message;
    }
}
