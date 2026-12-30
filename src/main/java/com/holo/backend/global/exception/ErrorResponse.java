package com.holo.backend.global.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * ErrorResponse - 에러가 났을 때 프론트에 내려주는 응답 형태 (모든 API 공통).
 *
 * 예) { "status": 404, "code": "POST_NOT_FOUND", "message": "게시물을 찾을 수 없습니다." }
 * 입력값이 틀렸을 때는 어느 칸인지(field)도 함께 보낸다.
 * 예) { "status": 400, "code": "INVALID_INPUT", "message": "나를 포함해 2명 이상이어야 해요", "field": "capacity" }
 */
@JsonInclude(JsonInclude.Include.NON_NULL) // field가 없으면 응답에서 아예 뺀다
public record ErrorResponse(
        int status,
        String code,
        String message,
        String field
) {
    public static ErrorResponse of(ErrorCode errorCode, String message) {
        return of(errorCode, message, null);
    }

    public static ErrorResponse of(ErrorCode errorCode, String message, String field) {
        return new ErrorResponse(errorCode.getStatus().value(), errorCode.name(), message, field);
    }
}
