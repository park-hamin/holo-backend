package com.holo.backend.domain.board;

/** 글쓰기에서 인원을 어떻게 받을지. 하위 메뉴(Category)마다 정해져 있다. */
public enum PeopleMode {
    INPUT,  // 모집 인원을 직접 입력한다
    HELPER, // 도와줄 1명만 구한다 → 정원은 글쓴이까지 2명으로 고정
    NONE    // 모집이 아니다 (일반글)
}
