package com.louiekury.board.post.adapter.out.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@Table(name = "post_attachment_cleanup")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PostAttachmentCleanupEntity {
    @Id
    @Column(length = 36)
    private String postUuid;

    @Column(nullable = false, length = 36)
    private String authorUuid;

    @Column(nullable = false)
    private Instant nextAttemptAt;

    public PostAttachmentCleanupEntity(String postUuid, String authorUuid) {
        this.postUuid = postUuid;
        this.authorUuid = authorUuid;
        this.nextAttemptAt = Instant.now();
    }

    public void retryLater() {
        nextAttemptAt = Instant.now().plusSeconds(60);
    }
}
