package com.louiekury.board.post.application.port.in.dto;

import java.time.OffsetDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PostResponseDto {

    private final String postUuid;
    private final String boardUuid;
    private final String categoryUuid;
    private final String categoryName;
    private final String authorUuid;
    private final String nickname;
    private final String profileMediaId;
    private final String title;
    private final String content;
    private final long viewCount;
    private final long likeCount;
    private final long commentCount;
    private final Boolean likedByMe;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;
}
