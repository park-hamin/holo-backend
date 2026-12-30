package com.holo.backend.domain.post.dto;

import com.holo.backend.domain.post.Post;
import com.holo.backend.domain.post.PostRecruitment;
import com.holo.backend.domain.post.PriceOption;
import com.holo.backend.domain.post.RecruitStatus;

import java.time.Duration;
import java.time.OffsetDateTime;

/**
 * PostResponse - 프론트에 내려줄 게시물 응답 형태 (DTO).
 * Entity를 그대로 내보내지 않고, 프론트가 쓰는 모양으로 변환해서 보낸다.
 * 일반글이면 모집 관련 값은 null이다.
 * (record: 값만 담는 간단한 자바 문법. 자동으로 getter 등을 만들어줌)
 */
public record PostResponse(
        String id,
        String title,
        String category,     // 하위 메뉴 이름 (식재료 소분)
        String boardCode,    // 메뉴 코드 (SHARE) → 화면에서 색을 정할 때 쓴다
        String categoryCode, // 하위 메뉴 코드 (FOOD_SPLIT) → 화면에서 기본 도트 아이콘을 정할 때 쓴다
        String categoryIcon, // 하위 메뉴 아이콘 이름 (Salad)
        String icon,         // 글쓴이가 고른 도트 아이콘 코드 (WATERMELON). 고르지 않았으면 null
        String status,
        PriceOption priceOption,    // 나누는 방식. 없으면 null
        Integer originalPrice,      // 원가 (전체 금액)
        Integer pricePerPerson,     // 정원이 찼을 때 1인 금액 (0 = 무료)
        String participants, // "2/4" 형태 (모집글일 때만)
        String location,
        OffsetDateTime meetAt,      // 만날 시간
        String content,
        String timestamp
) {
    /** Post Entity → PostResponse 로 변환 */
    public static PostResponse from(Post p) {
        PostRecruitment r = p.getRecruitment(); // 일반글이면 null
        long joined = p.countJoined();

        return new PostResponse(
                String.valueOf(p.getId()),
                p.getTitle(),
                p.getCategory().getName(),
                p.getCategory().getBoard().getCode(),
                p.getCategory().getCode(),
                p.getCategory().getIcon(),
                p.getIcon(),
                r == null ? null : statusText(r, joined),
                r == null ? null : r.getPriceOption(),
                r == null ? null : r.getTotalPrice(),
                r == null ? null : r.getPricePerPerson(),
                r == null ? null : joined + "/" + r.getCapacity(),
                r == null ? null : r.getLocation(),
                r == null ? null : r.getMeetAt(),
                p.getContent(),
                timeAgo(p.getCreatedAt())
        );
    }

    /**
     * 모집 상태 코드 → 화면 글자.
     * "마감임박"은 DB에 저장하지 않고 여기서 계산한다: 한 자리만 남았거나, 만날 시간이 24시간 이내일 때.
     * 정원이 2명인 글은 올리자마자 한 자리만 남으므로, 자리 기준은 3명 이상일 때만 쓴다.
     */
    private static String statusText(PostRecruitment r, long joined) {
        if (r.getStatus() == RecruitStatus.CLOSED) return "모집 완료";

        boolean oneSeatLeft = r.getCapacity() >= 3 && r.getCapacity() - joined <= 1;
        boolean meetingSoon = r.getMeetAt() != null
                && r.getMeetAt().isBefore(OffsetDateTime.now().plusHours(24));
        return (oneSeatLeft || meetingSoon) ? "마감임박" : "모집중";
    }

    /** 작성 시각을 "방금 전 / N분 전 / N시간 전 / N일 전" 으로 변환 */
    private static String timeAgo(OffsetDateTime created) {
        if (created == null) return "";
        long minutes = Duration.between(created, OffsetDateTime.now()).toMinutes();
        if (minutes < 1) return "방금 전";
        if (minutes < 60) return minutes + "분 전";
        long hours = minutes / 60;
        if (hours < 24) return hours + "시간 전";
        return (hours / 24) + "일 전";
    }
}
