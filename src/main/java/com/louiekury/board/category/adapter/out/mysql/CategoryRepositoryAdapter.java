package com.louiekury.board.category.adapter.out.mysql;

import com.louiekury.board.category.adapter.out.mysql.entity.CategoryEntity;
import com.louiekury.board.category.adapter.out.mysql.repository.CategoryRepository;
import com.louiekury.board.category.application.port.in.dto.GetCategoryResponseDto;
import com.louiekury.board.category.application.port.out.CategoryQueryPort;
import com.louiekury.board.category.application.port.out.CategoryRepositoryPort;
import com.louiekury.board.category.domain.exception.CategoryNameAlreadyExistsException;
import com.louiekury.board.category.domain.model.CategoryDomain;
import com.louiekury.board.post.adapter.out.mysql.repository.PostRepository;
import java.util.List;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
public class CategoryRepositoryAdapter implements CategoryRepositoryPort, CategoryQueryPort {

    private final CategoryRepository categoryRepository;
    private final PostRepository postRepository;

    public CategoryRepositoryAdapter(CategoryRepository categoryRepository, PostRepository postRepository) {
        this.categoryRepository = categoryRepository;
        this.postRepository = postRepository;
    }

    @Override
    public Page<GetCategoryResponseDto> findCategories(String keyword, Pageable pageable) {
        long totalElements = categoryRepository.countByNameContaining(keyword);
        if (pageable.getOffset() >= totalElements) {
            return new PageImpl<>(List.of(), pageable, totalElements);
        }
        List<GetCategoryResponseDto> getCategoryResponseDtoList = categoryRepository
                .findByNameContainingOrderByNameAsc(keyword, pageable).stream()
                .map(this::toGetCategoryResponseDto)
                .toList();
        return new PageImpl<>(getCategoryResponseDtoList, pageable, totalElements);
    }

    @Override
    public List<GetCategoryResponseDto> findAllByOrderByNameAsc() {
        return categoryRepository.findAllByOrderByNameAsc().stream()
                .map(this::toGetCategoryResponseDto)
                .toList();
    }

    private GetCategoryResponseDto toGetCategoryResponseDto(CategoryEntity categoryEntity) {
        return new GetCategoryResponseDto(categoryEntity.getUuid(), categoryEntity.getName());
    }

    @Override
    public void save(CategoryDomain categoryDomain) {
        saveAndFlush(new CategoryEntity(categoryDomain.getCategoryUuid(), categoryDomain.getName()));
    }

    @Override
    public Optional<CategoryDomain> updateName(String categoryUuid, String name) {
        return categoryRepository.findForUpdateByUuid(categoryUuid).map((CategoryEntity categoryEntity) -> {
            CategoryDomain categoryDomain = CategoryDomain.fromPersistence(categoryEntity.getUuid(), categoryEntity.getName());
            categoryDomain.rename(name);
            categoryEntity.updateName(categoryDomain.getName());
            saveAndFlush(categoryEntity);
            return categoryDomain;
        });
    }

    @Override
    public boolean deleteByUuid(String categoryUuid) {
        // 새 게시글이 참조 해제와 삭제 사이에 이 카테고리를 지정하지 못하게 한다.
        if (categoryRepository.findForUpdateByUuid(categoryUuid).isEmpty()) {
            return false;
        }
        postRepository.clearCategory(categoryUuid);
        return categoryRepository.deleteByUuid(categoryUuid) > 0;
    }

    private void saveAndFlush(CategoryEntity categoryEntity) {
        try {
            categoryRepository.saveAndFlush(categoryEntity);
        } catch (DataIntegrityViolationException dataIntegrityViolationException) {
            if (dataIntegrityViolationException.getCause() instanceof ConstraintViolationException constraintViolationException) {
                String constraintName = constraintViolationException.getConstraintName();
                if ("category.uk_category_name".equalsIgnoreCase(constraintName) || "uk_category_name".equalsIgnoreCase(constraintName)) {
                    throw new CategoryNameAlreadyExistsException(dataIntegrityViolationException);
                }
            }
            throw dataIntegrityViolationException;
        }
    }
}
