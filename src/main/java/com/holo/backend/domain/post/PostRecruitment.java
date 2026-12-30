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

    @Column(name = "original_price")
    private Integer originalPrice; // 원가(전체 금액). 공평하게 나누는 글(TOTAL)은 price가 곧 원가라서 null

    @Column(name = "adult_only")
    private Boolean adultOnly = false;

    @Column(name = "same_gender_only")
    private Boolean sameGenderOnly = false;

    private String location;

    private Double lat;

    private Double lng;

    @Column(name = "meet_at")
    private OffsetDateTime meetAt;

    /**
     * 나누는 방식(PriceOption)을 DB의 세 칸(price_type, price, original_price)으로 바꿔 담는다.
     * 금액이 없는 글(option = null)은 세 칸을 기본값 그대로 둔다.
     */
    public void applyPrice(PriceOption option, Integer originalPrice, Integer pricePerPerson) {
        if (option == null) return;
        switch (option) {
            case EVEN -> {
                this.priceType = PriceType.TOTAL;
                this.price = originalPrice; // 전체 금액이 곧 원가라서 original_price는 비워 둔다
            }
            case AUTHOR_MORE -> {
                this.priceType = PriceType.PER_PERSON;
                this.price = pricePerPerson;
                this.originalPrice = originalPrice;
            }
            case FREE -> {
                this.priceType = PriceType.PER_PERSON;
                this.price = 0;
                this.originalPrice = originalPrice;
            }
        }
    }

    /** DB의 세 칸 → 나누는 방식. 금액이 없거나, 원가 없이 1인 금액만 있는 예전 글이면 null */
    public PriceOption getPriceOption() {
        if (price == null) return null;
        if (priceType == PriceType.TOTAL) return PriceOption.EVEN;
        if (price == 0) return PriceOption.FREE;
        return originalPrice == null ? null : PriceOption.AUTHOR_MORE;
    }

    /** 원가. 어느 칸에 저장했는지 신경 쓰지 않고 꺼내 쓰게 한다. */
    public Integer getTotalPrice() {
        return priceType == PriceType.TOTAL ? price : originalPrice;
    }

    /** 정원이 다 찼을 때 이웃 한 명이 내는 금액. 나누어떨어지지 않고 남는 몇 원은 글쓴이가 낸다. */
    public Integer getPricePerPerson() {
        if (price == null) return null;
        return priceType == PriceType.TOTAL ? price / capacity : price;
    }
}
