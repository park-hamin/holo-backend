package com.holo.backend.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * ErrorCode - 서비스에서 발생하는 에러 종류를 한 곳에 모아둔 목록.
 *
 * 새 에러가 필요하면 여기에 한 줄 추가하고, Service에서
 *   throw new BusinessException(ErrorCode.POST_NOT_FOUND);
 * 처럼 던지면 GlobalExceptionHandler가 알맞은 HTTP 응답으로 바꿔준다.
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 공통
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버에서 알 수 없는 오류가 발생했습니다."),

    // 사용자
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다."),

    // 메뉴
    CATEGORY_NOT_FOUND(HttpStatus.BAD_REQUEST, "존재하지 않는 메뉴입니다."),

    // 게시물
    POST_NOT_FOUND(HttpStatus.NOT_FOUND, "게시물을 찾을 수 없습니다.");

    private final HttpStatus status;
    private final String message;
}
