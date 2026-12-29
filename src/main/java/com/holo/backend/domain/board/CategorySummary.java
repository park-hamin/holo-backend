package com.holo.backend.domain.board;

/**
 * CategorySummary - 요약 쿼리의 결과 한 줄을 받는 그릇.
 *
 * 테이블과 1:1인 Entity가 아니라 "계산한 결과"라서 인터페이스로 받는다.
 * Spring Data가 쿼리의 컬럼 이름(AS postCount)과 메서드 이름(getPostCount)을 맞춰 값을 채워 준다.
 */
public interface CategorySummary {
    String getCategoryCode();
    Long getPostCount();

    // 대표 글. 글이 없으면 모두 null
    Long getTopPostId();
    String getTopPostTitle();
    String getTopPostIcon();
}
