package com.louiekury.board.category.application.port.in.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreateCategoryRequestDto {

    private final String name;
}
