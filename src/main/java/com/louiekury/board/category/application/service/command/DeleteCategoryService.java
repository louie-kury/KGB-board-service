package com.louiekury.board.category.application.service.command;

import com.louiekury.board.category.application.port.in.command.DeleteCategoryUseCase;
import com.louiekury.board.category.application.port.out.CategoryRepositoryPort;
import com.louiekury.board.category.domain.exception.CategoryNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeleteCategoryService implements DeleteCategoryUseCase {

    private final CategoryRepositoryPort categoryRepositoryPort;

    public DeleteCategoryService(CategoryRepositoryPort categoryRepositoryPort) {
        this.categoryRepositoryPort = categoryRepositoryPort;
    }

    @Override
    @Transactional
    public void deleteCategory(String categoryUuid) {
        if (!categoryRepositoryPort.deleteByUuid(categoryUuid)) {
            throw new CategoryNotFoundException();
        }
    }
}
