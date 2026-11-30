package com.holo.backend.domain.post;

import com.holo.backend.domain.post.dto.PostCreateRequest;
import com.holo.backend.domain.post.dto.PostResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * PostController - 게시물 관련 HTTP 요청을 받는 곳.
 *
 * 요청을 받아 PostService에 넘기고, 결과를 그대로 돌려주기만 한다.
 * (업무 로직은 PostService, 에러 응답은 GlobalExceptionHandler가 담당)
 *
 *   GET  /api/posts       게시물 목록
 *   GET  /api/posts/{id}  게시물 상세
 *   POST /api/posts       게시물 등록
 */
@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor // final 필드를 자동으로 생성자 주입
public class PostController {

    private final PostService postService;

    /** 게시물 목록 조회 */
    @GetMapping
    public List<PostResponse> getPostList() {
        return postService.getPostList();
    }

    /** 게시물 하나 조회 (상세 페이지) */
    @GetMapping("/{id}")
    public PostResponse getPost(@PathVariable Long id) {
        return postService.getPost(id);
    }

    /** 게시물 등록 (글쓰기) */
    @PostMapping
    public PostResponse createPost(@RequestBody PostCreateRequest req) {
        return postService.createPost(req);
    }
}
