package com.holo.backend.domain.board;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * CategoryRepository - 하위 메뉴(categories) DB 접근 담당.
 */
public interface CategoryRepository extends JpaRepository<Category, Long> {

    /**
     * 사용 중인 하위 메뉴를 메뉴(Board)까지 한 번에 불러온다. (메뉴 순서 → 하위 메뉴 순서)
     * 메뉴를 끄면(is_active = false) 그 안의 하위 메뉴도 함께 빠진다.
     */
    @Query("""
            SELECT c FROM Category c
            JOIN FETCH c.board b
            WHERE c.isActive = true AND b.isActive = true
            ORDER BY b.sortOrder, c.sortOrder
            """)
    List<Category> findAllActiveWithBoard();

    /**
     * 하위 메뉴마다 "지금 볼 만한 글"의 개수와 대표 글 하나를 구한다.
     *
     * 볼 만한 글
     *   - 모집글: 모집 중이고, 만날 시간이 아직 안 지난 글
     *   - 일반글: since(7일 전) 이후에 쓴 글
     * 대표 글 순서
     *   - 만날 시간이 가까운 글 → 최신 글
     *
     * ROW_NUMBER / COUNT ... OVER 는 JPQL로 쓰기 어려워서 PostgreSQL 문법 그대로 쓴다 (nativeQuery).
     */
    @Query(nativeQuery = true, value = """
            WITH visible AS (
              SELECT p.id, p.category_id, p.title, p.icon,
                     COUNT(*)     OVER (PARTITION BY p.category_id) AS post_count,
                     ROW_NUMBER() OVER (PARTITION BY p.category_id
                                        ORDER BY r.meet_at ASC NULLS LAST, p.id DESC) AS rank_no
              FROM posts p
              JOIN categories c ON c.id = p.category_id
              LEFT JOIN post_recruitments r ON r.post_id = p.id
              WHERE p.deleted_at IS NULL
                AND (
                  (c.post_type = 'RECRUIT' AND r.status = 'OPEN' AND (r.meet_at IS NULL OR r.meet_at > NOW()))
                  OR
                  (c.post_type = 'GENERAL' AND p.created_at >= :since)
                )
            )
            SELECT c.code                    AS "categoryCode",
                   COALESCE(v.post_count, 0) AS "postCount",
                   v.id                      AS "topPostId",
                   v.title                   AS "topPostTitle",
                   v.icon                    AS "topPostIcon"
            FROM categories c
            JOIN boards b ON b.id = c.board_id
            LEFT JOIN visible v ON v.category_id = c.id AND v.rank_no = 1
            WHERE c.is_active AND b.is_active
            ORDER BY b.sort_order, c.sort_order
            """)
    List<CategorySummary> findSummaries(@Param("since") OffsetDateTime since);

    /**
     * 화면 이름("식재료 소분")으로 사용 중인 하위 메뉴를 찾는다.
     * 지금은 프론트가 이름을 보내기 때문에 이름으로 찾는다. F4에서 코드(FOOD_SPLIT)로 바꾼다.
     */
    Optional<Category> findByNameAndIsActiveTrue(String name);
}
