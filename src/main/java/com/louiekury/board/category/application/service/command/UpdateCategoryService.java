package com.louiekury.board.category.application.service.command;

import com.louiekury.board.category.application.port.in.command.UpdateCategoryUseCase;
import com.louiekury.board.category.application.port.in.dto.UpdateCategoryRequestDto;
import com.louiekury.board.category.application.port.in.dto.UpdateCategoryResponseDto;
import com.louiekury.board.category.application.port.out.CategoryRepositoryPort;
import com.louiekury.board.category.domain.exception.CategoryNotFoundException;
import com.louiekury.board.category.domain.model.CategoryDomain;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdateCategoryService implements UpdateCategoryUseCase {

    private final CategoryRepositoryPort categoryRepositoryPort;

    public UpdateCategoryService(CategoryRepositoryPort categoryRepositoryPort) {
        this.categoryRepositoryPort = categoryRepositoryPort;
    }

    @Override
    @Transactional
    public UpdateCategoryResponseDto updateCategory(String categoryUuid, UpdateCategoryRequestDto updateCategoryRequestDto) {
        CategoryDomain categoryDomain = categoryRepositoryPort.updateName(categoryUuid, updateCategoryRequestDto.getName())
                .orElseThrow(CategoryNotFoundException::new);
        return new UpdateCategoryResponseDto(categoryDomain.getCategoryUuid(), categoryDomain.getName());
    }
}
