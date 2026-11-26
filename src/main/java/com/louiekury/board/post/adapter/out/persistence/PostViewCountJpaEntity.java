package com.louiekury.board.post.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "post_view_count")
class PostViewCountJpaEntity {
    @Id
    @Column(name = "post_uuid", columnDefinition = "char(36)")
    private String postUuid;

    @Column(name = "view_count", nullable = false)
    private long viewCount;
}
