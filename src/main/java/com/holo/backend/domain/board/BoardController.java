package com.holo.backend.domain.board;

import com.holo.backend.domain.board.dto.BoardResponse;
import com.holo.backend.domain.board.dto.CategorySummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * BoardController - 메뉴 관련 HTTP 요청을 받는 곳.
 *
 *   GET /api/boards          전체 메뉴 (하위 메뉴 포함)
 *   GET /api/boards/summary  하위 메뉴별 글 개수와 대표 글
 */
@RestController
@RequestMapping("/api/boards")
@RequiredArgsConstructor
public class BoardController {

    private final BoardService boardService;

    /** 전체 메뉴 조회 */
    @GetMapping
    public List<BoardResponse> getBoardList() {
        return boardService.getBoardList();
    }

    /** 하위 메뉴별 요약 조회 */
    @GetMapping("/summary")
    public List<CategorySummaryResponse> getCategorySummaryList() {
        return boardService.getCategorySummaryList();
    }
}
