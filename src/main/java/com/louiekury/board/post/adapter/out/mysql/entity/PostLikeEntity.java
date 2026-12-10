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

@Entity
@Table(name = "post_like", uniqueConstraints = @UniqueConstraint(name = "uk_post_like", columnNames = {"post_uuid", "actor_uuid"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PostLikeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "post_uuid", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String postUuid;

    @Getter
    @Column(name = "actor_uuid", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String actorUuid;

    @Column(name = "actor_role", length = 20)
    private String actorRole;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public PostLikeEntity(String postUuid, String actorUuid, String actorRole, LocalDateTime createdAt) {
        this.postUuid = postUuid;
        this.actorUuid = actorUuid;
        this.actorRole = actorRole;
        this.createdAt = createdAt;
    }
}
