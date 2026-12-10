package com.louiekury.board.board.application.port.in.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class BoardResultDto {

    private final String boardUuid;
    private final String name;
}
