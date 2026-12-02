package com.louiekury.board.board.application.port.in.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class BoardCreateRequestDto {

    private final String name;
}
