package com.holo.backend.global.exception;

/**
 * ErrorResponse - 에러가 났을 때 프론트에 내려주는 응답 형태 (모든 API 공통).
 *
 * 예) { "status": 404, "code": "POST_NOT_FOUND", "message": "게시물을 찾을 수 없습니다." }
 */
public record ErrorResponse(
        int status,
        String code,
        String message
) {
    public static ErrorResponse of(ErrorCode errorCode, String message) {
        return new ErrorResponse(errorCode.getStatus().value(), errorCode.name(), message);
    }
}
