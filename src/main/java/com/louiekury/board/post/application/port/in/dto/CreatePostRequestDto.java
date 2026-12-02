package com.louiekury.board.post.application.port.in.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreatePostRequestDto {

    private final String boardId;
    private final String categoryId;
    private final String title;
    private final String content;
}
