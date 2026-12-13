package com.louiekury.board.post.adapter.out.mysql.entity;

import com.louiekury.board.category.adapter.out.mysql.CategoryUuidConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;

@Getter
@Entity
@DynamicUpdate
@Table(name = "post", uniqueConstraints = @UniqueConstraint(name = "uk_post_uuid", columnNames = "uuid"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PostEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Getter(AccessLevel.NONE)
    private Long id;

    @Column(nullable = false, updatable = false, length = 36, columnDefinition = "CHAR(36)")
    private String uuid;

    @Column(name = "board_uuid", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String boardUuid;

    @Column(name = "category_uuid", length = 36, columnDefinition = "CHAR(36)")
    @Convert(converter = CategoryUuidConverter.class)
    private String categoryUuid;

    @Column(name = "author_uuid", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String authorUuid;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "view_count", nullable = false, columnDefinition = "BIGINT UNSIGNED DEFAULT 0")
    private long viewCount;

    @Column(name = "like_count", nullable = false, columnDefinition = "BIGINT UNSIGNED DEFAULT 0")
    private long likeCount;

    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "DATETIME")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", columnDefinition = "DATETIME")
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at", columnDefinition = "DATETIME")
    private LocalDateTime deletedAt;

    public PostEntity(String uuid, String boardUuid, String categoryUuid, String authorUuid,
                      String title, String content, LocalDateTime createdAt) {
        this.uuid = uuid;
        this.boardUuid = boardUuid;
        this.categoryUuid = categoryUuid;
        this.authorUuid = authorUuid;
        this.title = title;
        this.content = content;
        this.createdAt = createdAt;
    }

    public void update(String title, String content, LocalDateTime updatedAt) {
        if (title != null) {
            this.title = title;
        }
        if (content != null) {
            this.content = content;
        }
        this.updatedAt = updatedAt;
    }

    public void adjustLikeCount(int delta) {
        this.likeCount += delta;
    }

    public void softDelete(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }
}
