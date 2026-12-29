package com.holo.backend.domain.board;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * CategoryRepository - 하위 메뉴(categories) DB 접근 담당.
 */
public interface CategoryRepository extends JpaRepository<Category, Long> {

    /**
     * 화면 이름("식재료 소분")으로 사용 중인 하위 메뉴를 찾는다.
     * 지금은 프론트가 이름을 보내기 때문에 이름으로 찾는다. F4에서 코드(FOOD_SPLIT)로 바꾼다.
     */
    Optional<Category> findByNameAndIsActiveTrue(String name);
}
