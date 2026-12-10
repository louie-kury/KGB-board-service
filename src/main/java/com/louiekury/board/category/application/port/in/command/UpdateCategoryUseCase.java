package com.louiekury.board.category.application.port.in.command;

import com.louiekury.board.category.application.port.in.dto.UpdateCategoryRequestDto;
import com.louiekury.board.category.application.port.in.dto.UpdateCategoryResponseDto;

public interface UpdateCategoryUseCase {

    UpdateCategoryResponseDto updateCategory(String categoryUuid, UpdateCategoryRequestDto updateCategoryRequestDto);
}
