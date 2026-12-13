package com.louiekury.board.post.adapter.out.mysql.repository;

import com.louiekury.board.post.adapter.out.mysql.entity.PostAttachmentCleanupEntity;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface PostAttachmentCleanupRepository extends JpaRepository<PostAttachmentCleanupEntity, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PostAttachmentCleanupEntity> findFirstByNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(Instant now);
}
