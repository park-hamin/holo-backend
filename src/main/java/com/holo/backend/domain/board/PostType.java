package com.holo.backend.domain.board;

/** 글 종류. 하위 메뉴(Category)마다 정해져 있다. */
public enum PostType {
    RECRUIT, // 모집글: 정원, 참여하기, 금액이 있다
    GENERAL  // 일반글: 제목과 본문만 있다
}
