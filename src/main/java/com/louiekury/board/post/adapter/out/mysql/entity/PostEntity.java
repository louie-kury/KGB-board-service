package com.louiekury.board.post.adapter.out.mysql.entity;

import jakarta.persistence.Column;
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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Entity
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
    private String categoryUuid;

    @Column(name = "author_uuid", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String authorUuid;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "creation_snapshot", columnDefinition = "JSON", updatable = false)
    private PostCreationSnapshot postCreationSnapshot;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "DATETIME")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", columnDefinition = "DATETIME")
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at", columnDefinition = "DATETIME")
    private LocalDateTime deletedAt;

    @Column(name = "hidden_at", insertable = false, updatable = false)
    private LocalDateTime hiddenAt;

    public PostEntity(String uuid, String boardUuid, String categoryUuid, String authorUuid,
                      String title, String content, LocalDateTime createdAt, PostCreationSnapshot postCreationSnapshot) {
        this.uuid = uuid;
        this.boardUuid = boardUuid;
        this.categoryUuid = categoryUuid;
        this.authorUuid = authorUuid;
        this.title = title;
        this.content = content;
        this.createdAt = createdAt;
        this.postCreationSnapshot = postCreationSnapshot;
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

    public void softDelete(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }
}
