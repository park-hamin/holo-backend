package com.holo.backend.domain.post;

import com.holo.backend.domain.board.Category;
import com.holo.backend.domain.board.PeopleMode;
import com.holo.backend.domain.board.PostType;
import com.holo.backend.domain.board.PriceMode;
import com.holo.backend.domain.post.dto.PostCreateRequest;
import com.holo.backend.global.exception.BusinessException;
import com.holo.backend.global.exception.ErrorCode;

import java.time.OffsetDateTime;

/**
 * PostCreateValidator - 글쓰기 값이 올바른지 검사한다. 틀리면 어느 칸이 왜 틀렸는지 알려준다.
 *
 * 화면에서도 같은 검사를 하지만, 화면을 거치지 않고 요청을 보낼 수도 있으므로 서버에서도 꼭 검사한다.
 * 잘못된 값을 조용히 고쳐서 저장하지 않는다. (0명을 2명으로 바꾸면 글쓴이는 왜 바뀌었는지 모른다)
 */
final class PostCreateValidator {

    static final int TITLE_MAX = 60;
    static final int CONTENT_MAX = 2000;
    static final int LOCATION_MAX = 60;
    static final int CAPACITY_MIN = 2; // 글쓴이 포함이라 혼자(1명)는 모집이 아니다
    static final int CAPACITY_MAX = 30;
    static final int PRICE_MIN = 100;
    static final int PRICE_MAX = 10_000_000;
    static final int MEET_WITHIN_DAYS = 90;

    private PostCreateValidator() {
    }

    static void validate(PostCreateRequest req, Category category, OffsetDateTime now) {
        checkCommon(req);

        if (category.getPostType() == PostType.GENERAL) {
            check(hasNoRecruitValue(req), "categoryCode", "이 메뉴에는 모집 정보를 넣을 수 없어요");
            return;
        }
        checkCapacity(req, category.getPeopleMode());
        checkPrice(req, category.getPriceMode());
        checkMeetAt(req.meetAt(), now);
    }

    /** 모든 글에 공통인 값 */
    private static void checkCommon(PostCreateRequest req) {
        check(req.title() != null && !req.title().isBlank(), "title", "제목을 적어 주세요");
        check(req.title().trim().length() <= TITLE_MAX, "title", "제목은 " + TITLE_MAX + "자까지 쓸 수 있어요");
        check(req.content() == null || req.content().trim().length() <= CONTENT_MAX,
                "content", "내용은 " + String.format("%,d", CONTENT_MAX) + "자까지 쓸 수 있어요");
        check(req.location() == null || req.location().trim().length() <= LOCATION_MAX,
                "location", "만날 곳은 " + LOCATION_MAX + "자까지 쓸 수 있어요");
        check(req.icon() == null || PostIcon.exists(req.icon()), "icon", "없는 아이콘이에요. 다시 골라 주세요");
    }

    private static void checkCapacity(PostCreateRequest req, PeopleMode mode) {
        Integer capacity = req.capacity();
        if (mode == PeopleMode.HELPER) {
            // 도와줄 1명만 구하는 메뉴 → 정원은 서버가 2명으로 정한다
            check(capacity == null || capacity == CAPACITY_MIN, "capacity", "이 메뉴는 도와줄 이웃 1명만 구할 수 있어요");
            return;
        }
        check(capacity != null, "capacity", "모집 인원을 적어 주세요");
        check(capacity >= CAPACITY_MIN, "capacity", "나를 포함해 " + CAPACITY_MIN + "명 이상이어야 해요");
        check(capacity <= CAPACITY_MAX, "capacity", CAPACITY_MAX + "명까지 모집할 수 있어요");
    }

    private static void checkPrice(PostCreateRequest req, PriceMode mode) {
        PriceOption option = req.priceOption();

        switch (mode) {
            case NONE -> check(hasNoPrice(req), "priceOption", "이 메뉴에는 금액을 넣을 수 없어요");
            case FREE -> check((option == null || option == PriceOption.FREE)
                            && req.originalPrice() == null && req.pricePerPerson() == null,
                    "priceOption", "이 메뉴는 무료로만 나눌 수 있어요");
            case SPLIT -> check(option != null, "priceOption", "나누는 방식을 골라 주세요");
            case OPTIONAL -> check(option != null || hasNoPrice(req), "priceOption", "나누는 방식을 골라 주세요");
        }
        if (option == null || mode == PriceMode.FREE) return;

        // 원가: 무료로 나눌 때만 비워 둘 수 있다
        check(req.originalPrice() != null || option == PriceOption.FREE, "originalPrice", "원가를 적어 주세요");
        checkRange(req.originalPrice(), "originalPrice");

        // 1인 금액: "제가 더 낼게요"일 때만 받는다. 나머지는 원가로 계산된다
        if (option != PriceOption.AUTHOR_MORE) {
            check(req.pricePerPerson() == null, "pricePerPerson", "1인 금액은 '제가 더 낼게요'에서만 정할 수 있어요");
            return;
        }
        check(req.pricePerPerson() != null, "pricePerPerson", "1인 금액을 적어 주세요");
        checkRange(req.pricePerPerson(), "pricePerPerson");

        // 이웃이 1/n보다 많이 내면 글쓴이가 이득을 보게 된다
        int capacity = req.capacity() == null ? CAPACITY_MIN : req.capacity();
        int evenPrice = req.originalPrice() / capacity; // 정수 나눗셈이라 남는 몇 원은 버려진다 (글쓴이가 낸다)
        check(req.pricePerPerson() <= evenPrice, "pricePerPerson",
                String.format("공평하게 나눈 금액(%,d원)보다 클 수 없어요", evenPrice));
    }

    private static void checkRange(Integer price, String field) {
        if (price == null) return;
        check(price >= PRICE_MIN, field, String.format("%,d원 이상 적어 주세요", PRICE_MIN));
        check(price <= PRICE_MAX, field, String.format("%,d원까지 적을 수 있어요", PRICE_MAX));
    }

    private static void checkMeetAt(OffsetDateTime meetAt, OffsetDateTime now) {
        if (meetAt == null) return;
        check(meetAt.isAfter(now), "meetAt", "지난 시간은 고를 수 없어요");
        check(meetAt.isBefore(now.plusDays(MEET_WITHIN_DAYS)), "meetAt",
                "만날 시간은 " + MEET_WITHIN_DAYS + "일 안으로 골라 주세요");
    }

    private static boolean hasNoPrice(PostCreateRequest req) {
        return req.priceOption() == null && req.originalPrice() == null && req.pricePerPerson() == null;
    }

    private static boolean hasNoRecruitValue(PostCreateRequest req) {
        return hasNoPrice(req) && req.capacity() == null && req.meetAt() == null
                && (req.location() == null || req.location().isBlank());
    }

    /** 조건이 맞지 않으면 "어느 칸(field)이 왜(message) 틀렸는지"를 담아 던진다 */
    private static void check(boolean ok, String field, String message) {
        if (!ok) throw new BusinessException(ErrorCode.INVALID_INPUT, field, message);
    }
}
