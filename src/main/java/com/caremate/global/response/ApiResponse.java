package com.caremate.global.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;

@Getter
@JsonInclude(JsonInclude.Include.NON_NULL) // null값도 항상 표시
public class ApiResponse<T> {
    private final boolean success;
    private final T data;
    private final ErrorBody error;

    private ApiResponse(boolean success, T data, ErrorBody error){
        this.success = success;
        this.data = data;
        this.error = error;
    }

    // API 요청 성공시 반환 형태(데이터 있음)
    public static <T> ApiResponse<T> success(T data){
        return new ApiResponse<>(true, data, null);
    }
    // API 요청 성공시 반환 형태(데이터 없음)
    public static ApiResponse<Void> success(){
        return new ApiResponse<>(true, null, null);
    }
    // API 요청 실패시 반환 형태
    public static ApiResponse<Void> error(String code, String message) {
        return new ApiResponse<>(false, null, new ErrorBody(code, message));
    }

    // 에러 반환 형태
    @Getter
    public static class ErrorBody {
        private final String code;
        private final String message;
        public ErrorBody(String code, String message) {
            this.code = code;
            this.message = message;
        }
    }
}
