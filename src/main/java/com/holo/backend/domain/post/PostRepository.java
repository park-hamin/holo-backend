package com.holo.backend.domain.post;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * PostRepository - 게시물 DB 접근 담당.
 * JpaRepository를 상속하면 기본 CRUD(저장/조회/삭제)가 자동으로 생김.
 * (조회 메서드 이름은 Spring Data 규칙에 따라 find 로 시작)
 */
public interface PostRepository extends JpaRepository<Post, Long> {

    /**
     * [목록 1단계] 조건에 맞는 글의 번호(id)만 최신순으로 찾는다.
     *
     * 글과 참여 기록을 JOIN하면 글 하나가 참여자 수만큼 여러 줄이 된다.
     * 그 상태에서 "20줄"을 자르면 글 20개가 아니므로, 번호를 먼저 자르고 내용은 2단계에서 가져온다.
     *
     * - 조건이 null이면 그 조건으로는 거르지 않는다.
     * - 꺼 둔 메뉴(is_active = false)의 글은 목록에 나오지 않는다.
     * - openOnly: 모집이 끝난 글을 뺀다. 일반글은 모집 정보가 없으므로(r IS NULL) 그대로 나온다.
     */
    @Query("""
            SELECT p.id FROM Post p
            JOIN p.category c
            JOIN c.board b
            LEFT JOIN p.recruitment r
            WHERE p.deletedAt IS NULL
              AND c.isActive = true AND b.isActive = true
              AND p.id < :cursor
              AND (:board IS NULL OR b.code = :board)
              AND (:category IS NULL OR c.code = :category)
              AND (:openOnly = false OR r IS NULL OR r.status = RecruitStatus.OPEN)
              AND (:titlePattern IS NULL OR LOWER(p.title) LIKE :titlePattern ESCAPE '!')
            ORDER BY p.id DESC
            """)
    List<Long> findIdsBySearch(@Param("cursor") long cursor,
                               @Param("board") String board,
                               @Param("category") String category,
                               @Param("openOnly") boolean openOnly,
                               @Param("titlePattern") String titlePattern,
                               Limit limit);

    /**
     * [목록 2단계] 1단계에서 찾은 글들을 화면에 필요한 정보까지 한 번에 불러온다 (최신순).
     * JOIN FETCH: 하위 메뉴·모집 정보·참여 기록을 쿼리 한 번으로 같이 가져온다.
     *   (안 하면 글마다 추가 쿼리가 나간다 = N+1 문제)
     * LEFT: 모집 정보나 참여 기록이 없는 글(일반글)도 빠지지 않게 한다.
     */
    @Query("""
            SELECT DISTINCT p FROM Post p
            JOIN FETCH p.category c
            JOIN FETCH c.board
            LEFT JOIN FETCH p.recruitment
            LEFT JOIN FETCH p.participants
            WHERE p.id IN :ids
            ORDER BY p.id DESC
            """)
    List<Post> findAllWithDetailsByIds(@Param("ids") List<Long> ids);

    /**
     * 게시물 하나를 화면에 필요한 정보까지 함께 불러옴 (상세 페이지용, 삭제된 글 제외).
     */
    @Query("""
            SELECT p FROM Post p
            JOIN FETCH p.category c
            JOIN FETCH c.board
            LEFT JOIN FETCH p.recruitment
            LEFT JOIN FETCH p.participants
            WHERE p.id = :id AND p.deletedAt IS NULL
            """)
    Optional<Post> findByIdWithDetails(@Param("id") Long id);
}
