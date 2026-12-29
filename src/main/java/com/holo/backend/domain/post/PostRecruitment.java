package com.holo.backend.domain.post;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

/**
 * post_recruitments 테이블과 매핑되는 Entity. (모집글 전용 정보)
 *
 * 글(posts)과 1:1. 모집글에만 있고, 일반글에는 없다.
 *
 * 필드에 적은 기본값(= 2, = false 등)은 꼭 필요하다.
 * JPA는 값이 없는 칸에도 NULL을 직접 넣으므로, DB의 DEFAULT가 적용되지 않기 때문이다.
 */
@Entity
@Table(name = "post_recruitments")
@Getter
@Setter
public class PostRecruitment {

    // 자동 번호를 만들지 않고 글의 id를 그대로 쓴다 (아래 @MapsId가 채워 준다)
    @Id
    @Column(name = "post_id")
    private Long postId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id")
    private Post post;

    private Integer capacity; // 정원 (글쓴이 포함)

    @Column(name = "min_people")
    private Integer minPeople = 2; // 최소 인원 (글쓴이 포함)

    @Enumerated(EnumType.STRING)
    @Column(name = "join_type")
    private JoinType joinType = JoinType.FIRST_COME;

    @Enumerated(EnumType.STRING)
    private RecruitStatus status = RecruitStatus.OPEN;

    @Enumerated(EnumType.STRING)
    @Column(name = "close_reason")
    private CloseReason closeReason; // 모집 중이면 null

    private Integer price; // 금액(원). null = 금액 없음, 0 = 무료

    @Enumerated(EnumType.STRING)
    @Column(name = "price_type")
    private PriceType priceType = PriceType.PER_PERSON;

    @Column(name = "adult_only")
    private Boolean adultOnly = false;

    @Column(name = "same_gender_only")
    private Boolean sameGenderOnly = false;

    private String location;

    private Double lat;

    private Double lng;

    @Column(name = "meet_at")
    private OffsetDateTime meetAt;
}
