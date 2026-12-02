package com.louiekury.board.post.application.port.in.dto;

import java.time.OffsetDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PostDetailResultDto {

    private final String postId;
    private final String boardId;
    private final String categoryId;
    private final String categoryName;
    private final String authorUuid;
    private final String nickname;
    private final String title;
    private final String content;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;
}
