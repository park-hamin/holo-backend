package com.holo.backend.global.exception;

import lombok.Getter;

/**
 * BusinessException - 서비스 로직에서 "예상한" 에러를 던질 때 쓰는 예외.
 * (예: 없는 게시물 조회, 마감된 모집에 참여 등)
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;
    private final String field; // 잘못된 입력칸 이름. 입력값 문제가 아니면 null

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, null, errorCode.getMessage());
    }

    /** 기본 메시지 대신 상황에 맞는 메시지를 넣고 싶을 때 */
    public BusinessException(ErrorCode errorCode, String message) {
        this(errorCode, null, message);
    }

    /** 어느 입력칸이 틀렸는지도 알려줄 때 (화면이 그 칸 아래에 메시지를 보여준다) */
    public BusinessException(ErrorCode errorCode, String field, String message) {
        super(message);
        this.errorCode = errorCode;
        this.field = field;
    }
}
