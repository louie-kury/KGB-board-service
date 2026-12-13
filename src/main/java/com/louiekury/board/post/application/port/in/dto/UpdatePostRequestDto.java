package com.louiekury.board.post.application.port.in.dto;

import java.util.List;
import java.util.UUID;
import lombok.Value;

@Value
public class UpdatePostRequestDto {

    String title;
    String content;
    List<UUID> mediaIds;
}
