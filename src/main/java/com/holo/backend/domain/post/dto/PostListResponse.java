package com.holo.backend.domain.post.dto;

import java.util.List;

/**
 * PostListResponse - 글 목록 한 묶음(최대 20개).
 */
public record PostListResponse(
        List<PostResponse> items,
        Long nextCursor // 다음 묶음을 요청할 때 cursor로 보낼 값. null이면 더 이상 글이 없다
) {}
