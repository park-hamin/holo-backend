package com.holo.backend.domain.participation;

/** 참여 상태. 참여 인원은 JOINED만 센다. */
public enum ParticipantStatus {
    PENDING,   // 승인 기다리는 중 (승인제)
    JOINED,    // 참여 확정
    REJECTED,  // 글쓴이가 거절
    EXPIRED,   // 승인 기한이 지났거나, 본인이 고른 인원 조건에 안 맞게 됨
    CANCELLED, // 본인이 취소
    REMOVED    // 글쓴이가 내보냄
}
