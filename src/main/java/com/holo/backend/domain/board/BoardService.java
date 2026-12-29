package com.holo.backend.domain.board;

import com.holo.backend.domain.board.dto.BoardResponse;
import com.holo.backend.domain.board.dto.CategorySummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * BoardService - 메뉴 관련 업무 로직 담당.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BoardService {

    private final CategoryRepository categoryRepository;

    // 일반글은 마감이 없으므로, 최근 며칠 안에 쓴 글만 "지금 볼 만한 글"로 센다
    private static final int GENERAL_POST_DAYS = 7;

    /** 전체 메뉴 조회 (메뉴 → 하위 메뉴 2단계, 화면에 보이는 순서대로) */
    public List<BoardResponse> getBoardList() {
        // DB에서는 하위 메뉴가 한 줄씩 나온다. 같은 메뉴끼리 묶어서 2단계로 만든다.
        // LinkedHashMap: 넣은 순서를 기억하는 Map. (보통 HashMap은 순서가 뒤섞여 메뉴 순서가 깨진다)
        Map<Board, List<Category>> categoriesByBoard = categoryRepository.findAllActiveWithBoard().stream()
                .collect(Collectors.groupingBy(Category::getBoard, LinkedHashMap::new, Collectors.toList()));

        return categoriesByBoard.entrySet().stream()
                .map(entry -> BoardResponse.of(entry.getKey(), entry.getValue()))
                .toList();
    }

    /** 하위 메뉴별 요약 조회 (글 개수 + 대표 글) — 도트 동네의 창문에 쓴다 */
    public List<CategorySummaryResponse> getCategorySummaryList() {
        OffsetDateTime since = OffsetDateTime.now().minusDays(GENERAL_POST_DAYS);
        return categoryRepository.findSummaries(since).stream()
                .map(CategorySummaryResponse::from)
                .toList();
    }
}
