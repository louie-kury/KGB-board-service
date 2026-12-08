package com.louiekury.board.post.adapter.out.mysql.repository;

import com.louiekury.board.post.adapter.out.mysql.entity.CategoryEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.Repository;

public interface CategoryRepository extends Repository<CategoryEntity, Long> {
    boolean existsByUuid(String categoryUuid);

    @Lock(LockModeType.PESSIMISTIC_READ)
    Optional<CategoryEntity> findByUuid(String categoryUuid);
}
