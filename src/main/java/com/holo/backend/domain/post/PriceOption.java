package com.holo.backend.domain.post;

/**
 * 글쓴이가 고르는 나누는 방식. (화면에서 쓰는 값)
 * DB에는 price_type, price, original_price 세 칸으로 나눠 저장한다. → PostRecruitment.applyPrice()
 */
public enum PriceOption {
    EVEN,        // 공평하게 나눠요 (1/n)
    AUTHOR_MORE, // 제가 더 낼게요 (이웃의 1인 금액을 글쓴이가 정한다)
    FREE         // 무료로 나눠요
}
