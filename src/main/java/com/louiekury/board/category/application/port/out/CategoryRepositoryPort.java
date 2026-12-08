package com.louiekury.board.category.application.port.out;

import com.louiekury.board.category.domain.model.CategoryDomain;
import java.util.Optional;

public interface CategoryRepositoryPort {

    void save(CategoryDomain categoryDomain);

    Optional<CategoryDomain> updateName(String categoryUuid, String name);

    boolean deleteByUuid(String categoryUuid);
}
