package com.holo.backend.domain.post;

/** 참여 방식. 글쓴이가 글을 쓸 때 고른다. */
public enum JoinType {
    FIRST_COME, // 선착순: 누르면 바로 확정
    APPROVAL    // 승인제: 글쓴이가 승인해야 확정
}
