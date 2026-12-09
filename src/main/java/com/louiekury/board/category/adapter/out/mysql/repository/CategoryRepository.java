package com.louiekury.board.category.adapter.out.mysql.repository;

import com.louiekury.board.category.adapter.out.mysql.entity.CategoryEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface CategoryRepository extends JpaRepository<CategoryEntity, Long> {

    long countByNameContaining(String keyword);

    List<CategoryEntity> findByNameContainingOrderByNameAsc(String keyword, Pageable pageable);

    List<CategoryEntity> findAllByOrderByNameAsc();

    Optional<CategoryEntity> findByUuid(String categoryUuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CategoryEntity> findForUpdateByUuid(String categoryUuid);

    boolean existsByUuid(String categoryUuid);

    boolean existsByName(String name);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select c from CategoryEntity c where c.uuid = :categoryUuid")
    Optional<CategoryEntity> findForPostCreation(@Param("categoryUuid") String categoryUuid);

    @Transactional
    @Modifying
    @Query("delete from CategoryEntity categoryEntity where categoryEntity.uuid = :categoryUuid")
    int deleteByUuid(@Param("categoryUuid") String categoryUuid);

}
