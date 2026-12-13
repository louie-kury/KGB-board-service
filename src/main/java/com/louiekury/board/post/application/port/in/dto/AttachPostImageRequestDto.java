package com.louiekury.board.post.application.port.in.dto;

import java.util.UUID;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class AttachPostImageRequestDto {

    private final UUID postUuid;
    private final UUID accountUuid;
    private final UUID mediaId;
}
