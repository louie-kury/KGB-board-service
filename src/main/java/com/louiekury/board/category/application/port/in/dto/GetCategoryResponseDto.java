package com.louiekury.board.category.application.port.in.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class GetCategoryResponseDto {

    private final String categoryUuid;
    private final String name;
}
