package com.holo.backend.domain.post;

import com.holo.backend.domain.board.Category;
import com.holo.backend.domain.board.CategoryRepository;
import com.holo.backend.domain.board.PostType;
import com.holo.backend.domain.participation.PostParticipant;
import com.holo.backend.domain.participation.PostParticipantRepository;
import com.holo.backend.domain.post.dto.PostCreateRequest;
import com.holo.backend.domain.post.dto.PostResponse;
import com.holo.backend.domain.user.User;
import com.holo.backend.domain.user.UserRepository;
import com.holo.backend.global.exception.BusinessException;
import com.holo.backend.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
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

    /** 게시물 목록 조회 (최신순) */
    public List<PostResponse> getPostList() {
        return postRepository.findAllWithParticipants().stream()
                .map(PostResponse::from) // 각 Post → PostResponse 로 변환
                .toList();
    }

    /** 게시물 하나 조회 (상세 페이지) */
    public PostResponse getPost(Long id) {
        Post post = postRepository.findByIdWithParticipants(id)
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

        // 프론트가 보낸 이름("식재료 소분")으로 하위 메뉴를 찾는다.
        Category category = categoryRepository.findByNameAndIsActiveTrue(req.category())
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.CATEGORY_NOT_FOUND, "존재하지 않는 메뉴입니다: " + req.category()));

        OffsetDateTime now = OffsetDateTime.now();

        // 모든 글에 공통으로 들어가는 정보
        Post post = new Post();
        post.setAuthor(author);
        post.setCategory(category);
        post.setRegion(author.getRegion()); // 글의 동네 = 글을 쓸 때의 작성자 동네
        post.setTitle(req.title());
        post.setContent(emptyToNull(req.content()));
        post.setCreatedAt(now);
        post.setUpdatedAt(now);

        // 일반글(혼잣말, 꿀팁 등)은 모집 정보와 참여자가 없으므로 여기서 끝난다.
        if (category.getPostType() == PostType.GENERAL) {
            return PostResponse.from(postRepository.save(post));
        }

        post.attachRecruitment(createRecruitment(req));
        keepUnreadablePrice(post, req.price());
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
    private static PostRecruitment createRecruitment(PostCreateRequest req) {
        PostRecruitment recruitment = new PostRecruitment();
        // 혼자서는 모집이 아니므로 최소 2명. 비워 두면 2명으로 본다.
        recruitment.setCapacity(req.capacity() == null ? 2 : Math.max(2, req.capacity()));
        recruitment.setPrice(PriceText.parse(req.price()));
        recruitment.setLocation(emptyToNull(req.location()));
        return recruitment;
    }

    /**
     * 숫자로 바꿀 수 없는 금액("1만원")은 버리지 않고 본문 끝에 남긴다.
     * 글쓰기 창이 응답을 기다리지 않고 입력값을 지우기 때문에, 여기서 거절하면 쓴 글이 사라진다.
     */
    private static void keepUnreadablePrice(Post post, String price) {
        if (emptyToNull(price) == null || post.getRecruitment().getPrice() != null) return;

        String note = "(금액: " + price.trim() + ")";
        post.setContent(post.getContent() == null ? note : post.getContent() + "\n\n" + note);
    }

    /** 빈 문자열("")이나 공백만 있으면 null 로 바꿔준다 (선택 입력값 정리용) */
    private static String emptyToNull(String value) {
        return (value == null || value.isBlank()) ? null : value;
    }
}
