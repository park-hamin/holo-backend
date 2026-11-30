package com.holo.backend.global.exception;

import lombok.Getter;

/**
 * BusinessException - 서비스 로직에서 "예상한" 에러를 던질 때 쓰는 예외.
 * (예: 없는 게시물 조회, 마감된 모집에 참여 등)
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    /** 기본 메시지 대신 상황에 맞는 메시지를 넣고 싶을 때 */
    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}
