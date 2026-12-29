package com.holo.backend.domain.board.dto;

import com.holo.backend.domain.board.Board;
import com.holo.backend.domain.board.Category;

import java.util.List;

/**
 * BoardResponse - 메뉴 하나와 그 안의 하위 메뉴들.
 */
public record BoardResponse(
        String code, // SHARE
        String name, // 같이 나눠요
        String icon,
        List<CategoryResponse> categories
) {
    public static BoardResponse of(Board board, List<Category> categories) {
        return new BoardResponse(
                board.getCode(),
                board.getName(),
                board.getIcon(),
                categories.stream().map(CategoryResponse::from).toList()
        );
    }
}
