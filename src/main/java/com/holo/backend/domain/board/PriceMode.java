package com.holo.backend.domain.board;

/** 글쓰기에서 금액을 어떻게 받을지. 하위 메뉴(Category)마다 정해져 있다. */
public enum PriceMode {
    SPLIT,    // 원가를 꼭 적고, 나누는 방식을 고른다 (식재료 소분)
    OPTIONAL, // 적어도 되고 안 적어도 된다 (배달 메이트)
    FREE,     // 항상 무료 (무료 나눔)
    NONE      // 금액 칸이 없다 (헬스 메이트, 일반글)
}
