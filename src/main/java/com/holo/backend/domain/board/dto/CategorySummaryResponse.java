package com.holo.backend.domain.board.dto;

import com.holo.backend.domain.board.CategorySummary;

/**
 * CategorySummaryResponse - 하위 메뉴 하나의 요약. (도트 동네에서 창문 하나)
 */
public record CategorySummaryResponse(
        String categoryCode, // FOOD_SPLIT
        long postCount,      // 지금 볼 만한 글 수
        TopPost topPost      // 대표 글. 글이 없으면 null
) {
    /** 창문에 보여줄 대표 글 */
    public record TopPost(
            String id,
            String title,
            String icon // 대표 도트 아이콘 코드. null이면 화면이 하위 메뉴의 기본 아이콘을 쓴다
    ) {}

    public static CategorySummaryResponse from(CategorySummary s) {
        TopPost topPost = (s.getTopPostId() == null)
                ? null
                : new TopPost(String.valueOf(s.getTopPostId()), s.getTopPostTitle(), s.getTopPostIcon());
        return new CategorySummaryResponse(s.getCategoryCode(), s.getPostCount(), topPost);
    }
}
