package com.louiekury.board.post.adapter.out.persistence;

import jakarta.persistence.*;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "post_like")
class PostLikeJpaEntity {
    @Id private Long id;
    private long postId;
    @Column(columnDefinition = "char(36)") private String actorUuid;
}
