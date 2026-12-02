package com.louiekury.board.post.application.port.in.dto;

import lombok.Value;

@Value
public class UpdatePostRequestDto {

    String title;
    String content;
}
