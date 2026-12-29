package com.holo.backend.domain.post.dto;

/**
 * PostSearchRequest - 글 목록 조회 조건. 주소의 ? 뒤에 붙는 값들을 그대로 받는다.
 *   GET /api/posts?board=SHARE&openOnly=true&cursor=57
 * 모두 선택 항목이다. 보내지 않은 조건은 null이고, 그 조건으로는 거르지 않는다.
 */
public record PostSearchRequest(
        String board,     // 메뉴 코드 (SHARE)
        String category,  // 하위 메뉴 코드 (FOOD_SPLIT)
        Boolean openOnly, // true면 모집이 끝난 글을 뺀다
        String keyword,   // 제목 검색어
        Long cursor       // 이 번호보다 오래된 글부터 (첫 요청에서는 보내지 않는다)
) {}
