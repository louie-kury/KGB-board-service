package com.louiekury.board.post.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "post")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class PostJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, columnDefinition = "char(36)")
    private String uuid;

    @Column(name = "board_id", nullable = false)
    private long boardId;

    @Column(name = "category_id", nullable = false)
    private long categoryId;

    @Column(name = "author_uuid", nullable = false, columnDefinition = "char(36)")
    private String authorUuid;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    PostJpaEntity(String uuid, long boardId, long categoryId, String authorUuid, String title,
                  String content, LocalDateTime createdAt) {
        this.uuid = uuid;
        this.boardId = boardId;
        this.categoryId = categoryId;
        this.authorUuid = authorUuid;
        this.title = title;
        this.content = content;
        this.createdAt = createdAt;
    }
}
