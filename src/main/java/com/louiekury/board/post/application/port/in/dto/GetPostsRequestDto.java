package com.louiekury.board.post.application.port.in.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetPostsRequestDto {

    private final String boardUuid;
    private final String categoryUuid;
    private final String authorUuid;
    private final String keyword;
    private final String accountUuid;
    private final int page;
    private final int size;
    private final String sort;
}
