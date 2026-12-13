package com.louiekury.board.post.adapter.out.mysql.repository;

import com.louiekury.board.post.adapter.out.mysql.entity.PostEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends JpaRepository<PostEntity, Long> {

    boolean existsByUuidAndDeletedAtIsNullAndLikeCountGreaterThan(String postUuid, int immediateLimit);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("""
            select p from PostEntity p where p.uuid = :postUuid and p.deletedAt is null
                and p.likeCount > :immediateLimit
            """)
    Optional<PostEntity> findPopularForShare(@Param("postUuid") String postUuid, @Param("immediateLimit") int immediateLimit);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PostEntity> findByUuidAndDeletedAtIsNull(String postUuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PostEntity> findByUuidAndAuthorUuidAndDeletedAtIsNull(String postUuid, String authorUuid);

    @Modifying
    @Query("update PostEntity postEntity set postEntity.categoryUuid = null where postEntity.categoryUuid = :categoryUuid")
    void clearCategory(@Param("categoryUuid") String categoryUuid);
}
