package com.holo.backend.domain.post;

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
     * 게시물 목록을 화면에 필요한 정보까지 한 번에 불러옴 (최신순, 삭제된 글 제외).
     * JOIN FETCH: 하위 메뉴·모집 정보·참여 기록을 쿼리 한 번으로 같이 가져온다.
     *   (안 하면 글마다 추가 쿼리가 나가서, 글 100개에 쿼리가 수백 번 실행된다 = N+1 문제)
     * LEFT: 모집 정보나 참여 기록이 없는 글(일반글)도 빠지지 않게 한다.
     * DISTINCT: JOIN 때문에 생기는 중복 게시물 제거.
     */
    @Query("""
            SELECT DISTINCT p FROM Post p
            JOIN FETCH p.category
            LEFT JOIN FETCH p.recruitment
            LEFT JOIN FETCH p.participants
            WHERE p.deletedAt IS NULL
            ORDER BY p.createdAt DESC
            """)
    List<Post> findAllWithParticipants();

    /**
     * 게시물 하나를 화면에 필요한 정보까지 함께 불러옴 (상세 페이지용, 삭제된 글 제외).
     */
    @Query("""
            SELECT p FROM Post p
            JOIN FETCH p.category
            LEFT JOIN FETCH p.recruitment
            LEFT JOIN FETCH p.participants
            WHERE p.id = :id AND p.deletedAt IS NULL
            """)
    Optional<Post> findByIdWithParticipants(@Param("id") Long id);
}
