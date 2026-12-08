package com.louiekury.board.post.adapter.in.web.vo;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class CreatePostResponseVo {
    @JsonUnwrapped
    private final PostDetailResponseVo postDetailResponseVo;
    private final long likeCount;
    private final long commentCount;
    private final boolean likedByMe;
}
