package com.louiekury.board.post.adapter.out.mysql.repository;

import com.louiekury.board.post.adapter.out.mysql.entity.PostLikeOutboxEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.Repository;

public interface PostLikeOutboxRepository extends Repository<PostLikeOutboxEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PostLikeOutboxEntity> findFirstByEventTypeAndPublishedAtIsNullOrderByIdAsc(String eventType);
}
