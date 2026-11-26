package com.louiekury.board.post.adapter.out.persistence;

import com.louiekury.board.global.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "post")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PostJpaEntity extends BaseEntity {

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

    @Column(columnDefinition = "json")
    private String authorProfile;

    @Column(name = "creation_snapshot", columnDefinition = "json", updatable = false)
    private String creationSnapshot;

    void update(String title, String content) {
        if (title != null) {
            this.title = title;
        }
        if (content != null) {
            this.content = content;
        }
        markEdited();
    }
}
