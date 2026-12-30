package com.holo.backend.domain.board.dto;

import com.holo.backend.domain.board.Category;
import com.holo.backend.domain.board.PeopleMode;
import com.holo.backend.domain.board.PostType;
import com.holo.backend.domain.board.PriceMode;

/**
 * CategoryResponse - 하위 메뉴 하나의 응답 형태.
 * 화면은 id 대신 code로 메뉴를 구분한다. (id는 환경마다 다를 수 있다)
 */
public record CategoryResponse(
        String code,          // FOOD_SPLIT
        String name,          // 식재료 소분
        String icon,          // lucide 아이콘 이름
        PostType postType,    // RECRUIT / GENERAL
        PriceMode priceMode,  // 글쓰기에서 금액 칸을 어떻게 보여줄지
        PeopleMode peopleMode // 글쓰기에서 인원 칸을 어떻게 보여줄지
) {
    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getCode(), c.getName(), c.getIcon(),
                c.getPostType(), c.getPriceMode(), c.getPeopleMode());
    }
}
