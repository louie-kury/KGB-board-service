package com.louiekury.board.post.adapter.out.mysql.repository;

import com.louiekury.board.post.adapter.out.mysql.entity.PostEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface PostRepository extends JpaRepository<PostEntity, Long> {

    Optional<PostEntity> findByUuid(String postUuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PostEntity> findByUuidAndAuthorUuidAndDeletedAtIsNull(String postUuid, String authorUuid);
}
