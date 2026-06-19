package com.caremate.global.response;

import lombok.Getter;

import java.time.LocalDateTime;

/**
 * 공통 응답 envelope (13장 global.response 패키지).
 *
 * ⚠️ 통합 주의: 이 클래스는 1번이 global 패키지에 구축할 ApiResponse를
 * 4번 모듈을 독립적으로 개발/테스트하기 위해 임시로 둔 것이다.
 * 실제 병합 시 1번이 작성한 동일 패키지의 클래스로 대체(또는 그대로 채택)한다.
 */
@Getter
public class ApiResponse<T> {

    private final boolean success;
    private final T data;
    private final ApiError error;
    private final LocalDateTime timestamp = LocalDateTime.now();

    private ApiResponse(boolean success, T data, ApiError error) {
        this.success = success;
        this.data = data;
        this.error = error;
    }

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null);
    }

    public static <T> ApiResponse<T> fail(String code, String message) {
        return new ApiResponse<>(false, null, new ApiError(code, message));
    }

    @Getter
    public static class ApiError {
        private final String code;
        private final String message;

        public ApiError(String code, String message) {
            this.code = code;
            this.message = message;
        }
    }
}
