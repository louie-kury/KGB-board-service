package com.louiekury.board.category.application.port.in.command;

import com.louiekury.board.category.application.port.in.dto.CreateCategoryRequestDto;
import com.louiekury.board.category.application.port.in.dto.CreateCategoryResponseDto;

public interface CreateCategoryUseCase {

    CreateCategoryResponseDto createCategory(CreateCategoryRequestDto createCategoryRequestDto);
}
