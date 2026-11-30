package com.holo.backend.domain.post;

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

    /** 게시물 등록 (글쓰기) — 게시물 저장 + 작성자 참여 등록을 하나의 작업으로 묶음 */
    @Transactional
    public PostResponse createPost(PostCreateRequest req) {
        // 작성자(임시 유저)를 불러온다.
        User author = userRepository.findById(TEMP_AUTHOR_ID)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.USER_NOT_FOUND,
                        "작성자(임시 유저 id=" + TEMP_AUTHOR_ID + ")를 찾을 수 없습니다."));

        // 프론트가 보낸 값으로 새 게시물을 만든다.
        Post post = new Post();
        post.setAuthor(author);
        post.setTitle(req.title());
        post.setCategory(req.category());
        post.setStatus("모집중"); // 새 글은 항상 "모집중" 으로 시작
        post.setPrice(emptyToNull(req.price()));
        post.setCapacity(req.capacity());
        post.setLocation(emptyToNull(req.location()));
        post.setContent(emptyToNull(req.content()));
        post.setCreatedAt(OffsetDateTime.now());

        Post saved = postRepository.save(post);

        // 정원이 있으면 작성자를 첫 참여자로 등록 → 목록에서 "1/N" 로 시작한다.
        if (req.capacity() != null) {
            PostParticipant participant = new PostParticipant();
            participant.setPost(saved);
            participant.setUser(author);
            participant.setJoinedAt(OffsetDateTime.now());
            postParticipantRepository.save(participant);
            saved.getParticipants().add(participant); // 응답의 참여 인원 계산에 반영
        }

        return PostResponse.from(saved);
    }

    /** 빈 문자열("")이나 공백만 있으면 null 로 바꿔준다 (선택 입력값 정리용) */
    private static String emptyToNull(String value) {
        return (value == null || value.isBlank()) ? null : value;
    }
}
