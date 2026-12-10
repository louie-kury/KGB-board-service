package com.louiekury.board.post.adapter.out.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "post_comment")
public class PostCommentEntity {

    @Id
    private Long id;

    @Column(name = "post_uuid")
    private String postUuid;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
