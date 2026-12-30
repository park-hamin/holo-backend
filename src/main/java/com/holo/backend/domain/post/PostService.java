package com.holo.backend.domain.post;

import com.holo.backend.domain.board.Category;
import com.holo.backend.domain.board.CategoryRepository;
import com.holo.backend.domain.board.PeopleMode;
import com.holo.backend.domain.board.PostType;
import com.holo.backend.domain.board.PriceMode;
import com.holo.backend.domain.participation.PostParticipant;
import com.holo.backend.domain.participation.PostParticipantRepository;
import com.holo.backend.domain.post.dto.PostCreateRequest;
import com.holo.backend.domain.post.dto.PostListResponse;
import com.holo.backend.domain.post.dto.PostResponse;
import com.holo.backend.domain.post.dto.PostSearchRequest;
import com.holo.backend.domain.user.User;
import com.holo.backend.domain.user.UserRepository;
import com.holo.backend.global.exception.BusinessException;
import com.holo.backend.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * PostService - 게시물 관련 "업무 로직" 담당.
 *
 * Controller는 요청을 받아 여기로 넘기기만 하고,
 * 실제 처리(조회·저장·규칙 적용)는 모두 Service에서 한다.
 *
 * @Transactional(readOnly = true): 기본은 읽기 전용 (조회 성능에 유리)
 * 저장·수정하는 메서드에만 @Transactional 을 따로 붙인다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final PostParticipantRepository postParticipantRepository;

    // 로그인 기능이 아직 없어서, 새 글의 작성자를 홍길동(id=1)으로 고정한다.
    // 나중에 로그인이 붙으면 이 값을 "현재 로그인한 사용자"로 교체하면 된다.
    private static final Long TEMP_AUTHOR_ID = 1L;

    // 목록에서 한 번에 보내는 글 수
    private static final int PAGE_SIZE = 20;

    /** 게시물 목록 조회 (최신순, 20개씩) */
    public PostListResponse getPostList(PostSearchRequest req) {
        // 21개를 찾아본다. 21개가 나오면 "다음 글이 더 있다"는 뜻이고, 화면에는 20개만 보낸다.
        List<Long> ids = postRepository.findIdsBySearch(
                req.cursor() == null ? Long.MAX_VALUE : req.cursor(), // 첫 요청이면 가장 최신 글부터
                emptyToNull(req.board()),
                emptyToNull(req.category()),
                Boolean.TRUE.equals(req.openOnly()),
                toTitlePattern(req.keyword()),
                Limit.of(PAGE_SIZE + 1));

        if (ids.isEmpty()) {
            return new PostListResponse(List.of(), null);
        }

        boolean hasNext = ids.size() > PAGE_SIZE;
        List<Long> pageIds = hasNext ? ids.subList(0, PAGE_SIZE) : ids;

        List<PostResponse> items = postRepository.findAllWithDetailsByIds(pageIds).stream()
                .map(PostResponse::from) // 각 Post → PostResponse 로 변환
                .toList();

        // 이번에 보낸 마지막 글의 번호 → 다음 요청은 이 번호보다 오래된 글부터
        Long nextCursor = hasNext ? pageIds.get(pageIds.size() - 1) : null;
        return new PostListResponse(items, nextCursor);
    }

    /** 게시물 하나 조회 (상세 페이지) */
    public PostResponse getPost(Long id) {
        Post post = postRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.POST_NOT_FOUND, "게시물을 찾을 수 없습니다. id=" + id));
        return PostResponse.from(post);
    }

    /** 게시물 등록 (글쓰기) — 게시물·모집 정보 저장 + 작성자 참여 등록을 하나의 작업으로 묶음 */
    @Transactional
    public PostResponse createPost(PostCreateRequest req) {
        // 작성자(임시 유저)를 불러온다.
        User author = userRepository.findById(TEMP_AUTHOR_ID)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.USER_NOT_FOUND,
                        "작성자(임시 유저 id=" + TEMP_AUTHOR_ID + ")를 찾을 수 없습니다."));

        // 화면이 보낸 코드(FOOD_SPLIT)로 하위 메뉴를 찾는다.
        Category category = categoryRepository.findByCodeAndIsActiveTrue(req.categoryCode())
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.CATEGORY_NOT_FOUND, "categoryCode", "메뉴를 골라 주세요"));

        OffsetDateTime now = OffsetDateTime.now();
        PostCreateValidator.validate(req, category, now); // 틀린 값이 있으면 여기서 멈춘다 (아무것도 저장 안 됨)

        // 모든 글에 공통으로 들어가는 정보
        Post post = new Post();
        post.setAuthor(author);
        post.setCategory(category);
        post.setRegion(author.getRegion()); // 글의 동네 = 글을 쓸 때의 작성자 동네
        post.setTitle(req.title().trim());
        post.setContent(emptyToNull(req.content()));
        post.setIcon(req.icon()); // null이면 화면이 하위 메뉴의 기본 아이콘을 보여준다
        post.setCreatedAt(now);
        post.setUpdatedAt(now);

        // 일반글(혼잣말, 꿀팁 등)은 모집 정보와 참여자가 없으므로 여기서 끝난다.
        if (category.getPostType() == PostType.GENERAL) {
            return PostResponse.from(postRepository.save(post));
        }

        post.attachRecruitment(createRecruitment(req, category));
        Post saved = postRepository.save(post); // cascade 덕분에 모집 정보도 함께 저장된다

        // 정원에는 작성자도 포함되므로 첫 참여자로 등록 → 목록에서 "1/N" 로 시작한다.
        PostParticipant participant = new PostParticipant();
        participant.setPost(saved);
        participant.setUser(author);
        participant.setJoinedAt(now);
        postParticipantRepository.save(participant);
        saved.getParticipants().add(participant); // 응답의 참여 인원 계산에 반영

        return PostResponse.from(saved);
    }

    /** 요청 값으로 모집 정보를 만든다. (상태·최소 인원·참여 방식은 PostRecruitment의 기본값을 쓴다) */
    private static PostRecruitment createRecruitment(PostCreateRequest req, Category category) {
        PostRecruitment recruitment = new PostRecruitment();
        // 도와줄 1명만 구하는 메뉴는 인원을 받지 않고 글쓴이까지 2명으로 정한다
        recruitment.setCapacity(category.getPeopleMode() == PeopleMode.HELPER ? 2 : req.capacity());
        // 무료 나눔 메뉴는 고르지 않아도 항상 무료
        PriceOption option = category.getPriceMode() == PriceMode.FREE ? PriceOption.FREE : req.priceOption();
        recruitment.applyPrice(option, req.originalPrice(), req.pricePerPerson());
        recruitment.setLocation(emptyToNull(req.location()));
        recruitment.setMeetAt(req.meetAt());
        return recruitment;
    }

    /**
     * 검색어 → SQL LIKE 모양. "수박" → "%수박%"
     * %와 _는 LIKE에서 "아무 글자"라는 뜻이라, 사용자가 입력한 것은 앞에 !를 붙여 글자 그대로 찾게 한다.
     */
    private static String toTitlePattern(String keyword) {
        if (emptyToNull(keyword) == null) return null;
        String escaped = keyword.trim().toLowerCase()
                .replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + escaped + "%";
    }

    /** 빈 문자열("")이나 공백만 있으면 null 로 바꿔준다 (선택 입력값 정리용). 앞뒤 공백도 뗀다 */
    private static String emptyToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
