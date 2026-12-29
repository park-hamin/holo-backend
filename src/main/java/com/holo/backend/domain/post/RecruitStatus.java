package com.holo.backend.domain.post;

/** 모집 상태. "마감임박"은 저장하지 않고 남은 자리로 계산한다. */
public enum RecruitStatus {
    OPEN,  // 모집중
    CLOSED // 모집 끝 (이유는 CloseReason)
}
