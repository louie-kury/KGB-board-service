package com.louiekury.board.category.application.port.in.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class GetCategoriesRequestDto {

    private final int page;
    private final String keyword;
}
