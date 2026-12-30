package com.holo.backend.domain.post.dto;

import com.holo.backend.domain.post.PriceOption;

import java.time.OffsetDateTime;

/**
 * PostCreateRequest - 글쓰기(게시물 등록) 요청 본문(JSON)을 담는 DTO.
 * 하위 메뉴마다 필요한 값이 다르다. 쓰지 않는 값은 보내지 않는다(null).
 * 값이 올바른지는 PostCreateValidator가 검사한다.
 */
public record PostCreateRequest(
        // 모든 글
        String categoryCode, // 하위 메뉴 코드 (FOOD_SPLIT)
        String title,
        String content,
        String icon,         // 대표 도트 아이콘 코드 (WATERMELON). 고르지 않으면 null

        // 모집글
        Integer capacity,         // 모집 인원 (글쓴이 포함)
        PriceOption priceOption,  // 나누는 방식. 금액이 없으면 null
        Integer originalPrice,    // 원가 (전체 금액, 원)
        Integer pricePerPerson,   // 1인 금액. "제가 더 낼게요"일 때만
        String location,          // 만날 곳 (선택)
        OffsetDateTime meetAt     // 만날 시간 (선택)
) {}
