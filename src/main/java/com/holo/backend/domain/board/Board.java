package com.holo.backend.domain.board;

import jakarta.persistence.*;
import lombok.Getter;

/**
 * boards 테이블과 매핑되는 Entity. (메뉴 = 도트 동네의 건물)
 *
 * 지금은 V파일로만 바꾸므로 @Setter를 두지 않는다. 관리자 페이지를 만들 때 수정 기능을 추가한다.
 */
@Entity
@Table(name = "boards")
@Getter
public class Board {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String code; // 프로그램이 쓰는 이름 (SHARE)

    private String name; // 화면에 보이는 이름 (같이 나눠요)

    private String icon;

    @Column(name = "sort_order")
    private Integer sortOrder;

    @Column(name = "is_active")
    private Boolean isActive;
}
