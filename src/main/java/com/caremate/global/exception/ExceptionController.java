package com.caremate.global.exception;

import lombok.Getter;

// throw new ExceptionController(ErrorCode.XXX) 넘겨주는 역할
@Getter
public class ExceptionController extends RuntimeException{

    private final ErrorCode errorCode;

    public ExceptionController(ErrorCode errorCode){
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    // 커스텀 에러 메시지 출력시 사용
    public ExceptionController(ErrorCode errorCode, String message){
        super(message);
        this.errorCode = errorCode;
    }
}
