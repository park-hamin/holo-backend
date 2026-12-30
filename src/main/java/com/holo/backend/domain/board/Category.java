package com.holo.backend.domain.board;

import jakarta.persistence.*;
import lombok.Getter;

/**
 * categories 테이블과 매핑되는 Entity. (하위 메뉴 = 도트 동네의 창문)
 */
@Entity
@Table(name = "categories")
@Getter
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 어느 메뉴에 속하는지: categories.board_id → boards.id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "board_id")
    private Board board;

    private String code; // FOOD_SPLIT

    private String name; // 식재료 소분

    private String icon;

    // STRING: DB에 "RECRUIT" 글자로 저장한다.
    // (기본값인 ORDINAL은 0, 1 같은 순서 번호로 저장해서, enum 순서를 바꾸면 값이 뒤섞인다)
    @Enumerated(EnumType.STRING)
    @Column(name = "post_type")
    private PostType postType;

    // 글쓰기 폼 모양: 화면은 이 두 값을 보고 금액·인원 칸을 그린다
    @Enumerated(EnumType.STRING)
    @Column(name = "price_mode")
    private PriceMode priceMode;

    @Enumerated(EnumType.STRING)
    @Column(name = "people_mode")
    private PeopleMode peopleMode;

    @Column(name = "sort_order")
    private Integer sortOrder;

    @Column(name = "is_active")
    private Boolean isActive;
}
