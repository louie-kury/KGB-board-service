package com.louiekury.board.comment.adapter.out.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface CommentJpaRepository extends JpaRepository<CommentJpaEntity, Long> {
    Optional<CommentJpaEntity> findByUuid(String uuid);

    interface PostReference {
        String getUuid();
        long getPostId();
    }

    Optional<PostReference> findProjectedByUuid(String uuid);
}
