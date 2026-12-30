package com.holo.backend.domain.post;

import com.holo.backend.domain.board.Category;
import com.holo.backend.domain.board.PeopleMode;
import com.holo.backend.domain.board.PostType;
import com.holo.backend.domain.board.PriceMode;
import com.holo.backend.domain.post.dto.PostCreateRequest;
import com.holo.backend.global.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 글쓰기 값 검사 규칙 테스트. DB와 서버 없이 규칙만 확인하므로 빠르다.
 */
class PostCreateValidatorTest {

    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-12-29T12:00:00+09:00");

    private final Category split = category(PostType.RECRUIT, PriceMode.SPLIT, PeopleMode.INPUT);       // 식재료 소분
    private final Category optional = category(PostType.RECRUIT, PriceMode.OPTIONAL, PeopleMode.INPUT); // 배달 메이트
    private final Category noPrice = category(PostType.RECRUIT, PriceMode.NONE, PeopleMode.INPUT);      // 헬스 메이트
    private final Category free = category(PostType.RECRUIT, PriceMode.FREE, PeopleMode.INPUT);         // 무료 나눔
    private final Category helper = category(PostType.RECRUIT, PriceMode.NONE, PeopleMode.HELPER);      // 빌려줘요
    private final Category general = category(PostType.GENERAL, PriceMode.NONE, PeopleMode.NONE);       // 그냥 수다

    @Test
    @DisplayName("올바른 글은 통과한다")
    void valid() {
        assertOk(split, req(4, PriceOption.EVEN, 20000, null, null));
        assertOk(split, req(4, PriceOption.AUTHOR_MORE, 20000, 5000, NOW.plusDays(1))); // 1/n과 같은 금액까지는 된다
        assertOk(split, req(4, PriceOption.FREE, null, null, null));
        assertOk(split, req(4, PriceOption.FREE, 20000, null, null));
        assertOk(optional, req(2, null, null, null, null));
        assertOk(noPrice, req(30, null, null, null, NOW.plusMinutes(1)));
        assertOk(free, req(3, null, null, null, null));
        assertOk(helper, req(null, null, null, null, null));
        assertOk(general, req(null, null, null, null, null));
    }

    @Test
    @DisplayName("모집 인원: 비었거나 2명보다 적거나 30명보다 많으면 거절")
    void capacity() {
        assertError(noPrice, req(null, null, null, null, null), "capacity", "모집 인원을 적어 주세요");
        assertError(noPrice, req(0, null, null, null, null), "capacity", "나를 포함해 2명 이상이어야 해요");
        assertError(noPrice, req(1, null, null, null, null), "capacity", "나를 포함해 2명 이상이어야 해요");
        assertError(noPrice, req(-5, null, null, null, null), "capacity", "나를 포함해 2명 이상이어야 해요");
        assertError(noPrice, req(31, null, null, null, null), "capacity", "30명까지 모집할 수 있어요");
        assertError(helper, req(5, null, null, null, null), "capacity", "이 메뉴는 도와줄 이웃 1명만 구할 수 있어요");
    }

    @Test
    @DisplayName("금액: 메뉴의 금액 방식에 맞지 않으면 거절")
    void priceMode() {
        assertError(split, req(4, null, null, null, null), "priceOption", "나누는 방식을 골라 주세요");
        assertError(optional, req(4, null, 20000, null, null), "priceOption", "나누는 방식을 골라 주세요");
        assertError(noPrice, req(4, PriceOption.EVEN, 20000, null, null), "priceOption", "이 메뉴에는 금액을 넣을 수 없어요");
        assertError(free, req(4, PriceOption.EVEN, 20000, null, null), "priceOption", "이 메뉴는 무료로만 나눌 수 있어요");
    }

    @Test
    @DisplayName("금액: 원가와 1인 금액의 범위")
    void priceRange() {
        assertError(split, req(4, PriceOption.EVEN, null, null, null), "originalPrice", "원가를 적어 주세요");
        assertError(split, req(4, PriceOption.EVEN, 0, null, null), "originalPrice", "100원 이상 적어 주세요");
        assertError(split, req(4, PriceOption.EVEN, 99, null, null), "originalPrice", "100원 이상 적어 주세요");
        assertError(split, req(4, PriceOption.EVEN, 10_000_001, null, null), "originalPrice", "10,000,000원까지 적을 수 있어요");
        assertError(split, req(4, PriceOption.EVEN, 20000, 100, null), "pricePerPerson", "1인 금액은 '제가 더 낼게요'에서만 정할 수 있어요");
        assertError(split, req(4, PriceOption.AUTHOR_MORE, 20000, null, null), "pricePerPerson", "1인 금액을 적어 주세요");
    }

    @Test
    @DisplayName("글쓴이가 이득을 볼 수 없다: 1인 금액은 1/n을 넘을 수 없다")
    void authorCannotProfit() {
        assertError(split, req(4, PriceOption.AUTHOR_MORE, 20000, 5001, null),
                "pricePerPerson", "공평하게 나눈 금액(5,000원)보다 클 수 없어요");
        // 나누어떨어지지 않을 때: 20,000 / 3 = 6,666 (남는 2원은 글쓴이 몫)
        assertOk(split, req(3, PriceOption.AUTHOR_MORE, 20000, 6666, null));
        assertError(split, req(3, PriceOption.AUTHOR_MORE, 20000, 6667, null),
                "pricePerPerson", "공평하게 나눈 금액(6,666원)보다 클 수 없어요");
    }

    @Test
    @DisplayName("만날 시간: 지난 시간과 90일 뒤는 거절")
    void meetAt() {
        assertError(noPrice, req(2, null, null, null, NOW), "meetAt", "지난 시간은 고를 수 없어요");
        assertError(noPrice, req(2, null, null, null, NOW.plusDays(91)), "meetAt", "만날 시간은 90일 안으로 골라 주세요");
    }

    @Test
    @DisplayName("일반글에는 모집 정보를 넣을 수 없다")
    void generalPost() {
        assertError(general, req(4, null, null, null, null), "categoryCode", "이 메뉴에는 모집 정보를 넣을 수 없어요");
        assertError(general, req(null, null, null, null, NOW.plusDays(1)), "categoryCode", "이 메뉴에는 모집 정보를 넣을 수 없어요");
    }

    @Test
    @DisplayName("제목: 비었거나 60자를 넘으면 거절")
    void title() {
        assertError(general, titled("   "), "title", "제목을 적어 주세요");
        assertError(general, titled(null), "title", "제목을 적어 주세요");
        assertOk(general, titled("가".repeat(60)));
        assertError(general, titled("가".repeat(61)), "title", "제목은 60자까지 쓸 수 있어요");
    }

    @Test
    @DisplayName("아이콘: 고르지 않아도 되고, 목록에 없는 코드는 거절")
    void icon() {
        assertOk(general, withIcon(null));
        assertOk(general, withIcon("WATERMELON"));
        for (String wrong : new String[]{"NOPE", "watermelon", "", " WATERMELON"}) {
            assertError(general, withIcon(wrong), "icon", "없는 아이콘이에요. 다시 골라 주세요");
        }
    }

    // ----- 도우미 -----

    private static Category category(PostType postType, PriceMode priceMode, PeopleMode peopleMode) {
        Category category = mock(Category.class); // DB 없이 필요한 값만 흉내 낸다
        when(category.getPostType()).thenReturn(postType);
        when(category.getPriceMode()).thenReturn(priceMode);
        when(category.getPeopleMode()).thenReturn(peopleMode);
        return category;
    }

    private static PostCreateRequest req(Integer capacity, PriceOption option, Integer original, Integer perPerson,
                                         OffsetDateTime meetAt) {
        return new PostCreateRequest("CODE", "제목", null, null, capacity, option, original, perPerson, null, meetAt);
    }

    private static PostCreateRequest titled(String title) {
        return new PostCreateRequest("CODE", title, null, null, null, null, null, null, null, null);
    }

    private static PostCreateRequest withIcon(String icon) {
        return new PostCreateRequest("CODE", "제목", null, icon, null, null, null, null, null, null);
    }

    private static void assertOk(Category category, PostCreateRequest req) {
        PostCreateValidator.validate(req, category, NOW); // 예외가 나면 테스트 실패
    }

    private static void assertError(Category category, PostCreateRequest req, String field, String message) {
        BusinessException e = catchThrowableOfType(BusinessException.class,
                () -> PostCreateValidator.validate(req, category, NOW));
        assertThat(e).as("거절되어야 하는데 통과함").isNotNull();
        assertThat(e.getField()).isEqualTo(field);
        assertThat(e).hasMessage(message);
    }
}
