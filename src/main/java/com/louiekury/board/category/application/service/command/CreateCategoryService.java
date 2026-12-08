package com.louiekury.board.category.application.service.command;

import com.louiekury.board.category.application.port.in.command.CreateCategoryUseCase;
import com.louiekury.board.category.application.port.in.dto.CreateCategoryRequestDto;
import com.louiekury.board.category.application.port.in.dto.CreateCategoryResponseDto;
import com.louiekury.board.category.application.port.out.CategoryRepositoryPort;
import com.louiekury.board.category.domain.model.CategoryDomain;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateCategoryService implements CreateCategoryUseCase {

    private final CategoryRepositoryPort categoryRepositoryPort;

    public CreateCategoryService(CategoryRepositoryPort categoryRepositoryPort) {
        this.categoryRepositoryPort = categoryRepositoryPort;
    }

    @Override
    @Transactional
    public CreateCategoryResponseDto createCategory(CreateCategoryRequestDto createCategoryRequestDto) {
        CategoryDomain categoryDomain = CategoryDomain.create(createCategoryRequestDto.getName());
        categoryRepositoryPort.save(categoryDomain);
        return new CreateCategoryResponseDto(categoryDomain.getCategoryUuid(), categoryDomain.getName());
    }
}
