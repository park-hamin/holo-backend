package com.holo.backend.global.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * GlobalExceptionHandler - 모든 Controller에서 터진 예외를 한 곳에서 받아
 * 같은 모양(ErrorResponse)의 응답으로 바꿔준다.
 *
 * 덕분에 Controller·Service는 try-catch 없이 예외만 던지면 된다.
 * ResponseEntityExceptionHandler를 상속해서, Spring 기본 예외(잘못된 JSON, 없는 주소 등)는
 * 원래대로 400·404 같은 알맞은 상태 코드로 응답한다.
 * (입력값 검사 @Valid 에러 처리는 기능 1단계 F4에서 추가 예정)
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    /** 서비스에서 일부러 던진 예외 (없는 게시물 등) */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(BusinessException e) {
        ErrorCode errorCode = e.getErrorCode();
        return ResponseEntity
                .status(errorCode.getStatus())
                .body(ErrorResponse.of(errorCode, e.getMessage()));
    }

    /** 예상하지 못한 예외 → 500. 원인은 서버 로그에만 남기고, 응답에는 내부 정보를 숨긴다. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(Exception e) {
        log.error("처리되지 않은 예외", e);
        ErrorCode errorCode = ErrorCode.INTERNAL_ERROR;
        return ResponseEntity
                .status(errorCode.getStatus())
                .body(ErrorResponse.of(errorCode, errorCode.getMessage()));
    }
}
