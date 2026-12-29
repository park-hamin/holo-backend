package com.holo.backend.domain.board.dto;

import com.holo.backend.domain.board.Category;
import com.holo.backend.domain.board.PostType;

/**
 * CategoryResponse - 하위 메뉴 하나의 응답 형태.
 * 화면은 id 대신 code로 메뉴를 구분한다. (id는 환경마다 다를 수 있다)
 */
public record CategoryResponse(
        String code,      // FOOD_SPLIT
        String name,      // 식재료 소분
        String icon,      // lucide 아이콘 이름
        PostType postType // RECRUIT / GENERAL → 글쓰기에서 정원·금액 칸을 보여줄지 정한다
) {
    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getCode(), c.getName(), c.getIcon(), c.getPostType());
    }
}
