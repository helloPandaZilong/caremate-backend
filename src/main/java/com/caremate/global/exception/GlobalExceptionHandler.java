package com.caremate.global.exception;

import com.caremate.global.response.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * ⚠️ 통합 주의: 1번이 구축하는 global.exception.GlobalExceptionHandler로
 * 완전히 대체/병합되어야 한다. 4번 모듈 단독 실행을 위한 임시 버전.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException e) {
        return ResponseEntity.status(e.getErrorCode().getStatus())
                .body(ApiResponse.fail(e.getErrorCode().getCode(), e.getMessage()));
    }
}
