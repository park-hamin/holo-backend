package com.holo.backend.domain.region;

import jakarta.persistence.*;
import lombok.Getter;

/**
 * regions 테이블과 매핑되는 Entity. (동네)
 *
 * 동네는 V파일로만 넣고 화면에서 고치지 않으므로 @Setter를 두지 않는다.
 * created_at은 프로그램에서 쓰지 않아 필드로 만들지 않았다. (DB가 기본값을 채움)
 */
@Entity
@Table(name = "regions")
@Getter
public class Region {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String code; // 행정동 코드 (아직 비어 있음)

    private String sido;

    private String sigungu;

    private String name; // 화면에 보이는 이름 (연남동)

    private Double lat;

    private Double lng;

    @Column(name = "is_active")
    private Boolean isActive;
}
