package com.louiekury.board.post.application.port.in.dto;

import java.util.List;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreatePostRequestDto {

    private final UUID boardUuid;
    private final UUID categoryUuid;
    private final String title;
    private final String content;
    private final UUID accountUuid;
    private final List<UUID> mediaIds;
}
