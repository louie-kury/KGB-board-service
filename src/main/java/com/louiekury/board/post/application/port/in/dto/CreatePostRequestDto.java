package com.louiekury.board.post.application.port.in.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreatePostRequestDto {

    private final String boardUuid;
    private final String categoryUuid;
    private final String title;
    private final String content;
}
