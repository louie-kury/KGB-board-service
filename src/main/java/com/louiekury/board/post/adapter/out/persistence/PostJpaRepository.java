package com.louiekury.board.post.adapter.out.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface PostJpaRepository extends JpaRepository<PostJpaEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PostJpaEntity> findLockedByIdAndDeletedAtIsNull(long id);

    Optional<PostJpaEntity> findByUuidAndDeletedAtIsNull(String uuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PostJpaEntity> findLockedByUuidAndDeletedAtIsNull(String uuid);
}
