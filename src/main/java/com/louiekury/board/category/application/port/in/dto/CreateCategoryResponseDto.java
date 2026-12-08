package com.louiekury.board.category.application.port.in.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CreateCategoryResponseDto {

    private final String categoryUuid;
    private final String name;
}
