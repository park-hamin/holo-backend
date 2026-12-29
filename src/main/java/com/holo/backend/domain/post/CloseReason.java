package com.holo.backend.domain.post;

/** 모집이 끝난 이유. 빈자리가 생겼을 때 다시 열어도 되는 글(FULL)인지 구분하는 데 쓴다. */
public enum CloseReason {
    FULL,       // 정원이 다 참
    MANUAL,     // 글쓴이가 직접 마감
    TIME,       // 시간이 지남
    NOT_ENOUGH, // 최소 인원을 못 채움
    CANCELLED   // 글쓴이가 모임을 취소
}
