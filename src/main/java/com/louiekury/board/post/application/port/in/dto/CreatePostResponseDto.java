package com.louiekury.board.post.application.port.in.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class CreatePostResponseDto {
    private final PostResponseDto postResponseDto;
    private final long likeCount = 0;
    private final long commentCount = 0;
    private final boolean likedByMe = false;
}
