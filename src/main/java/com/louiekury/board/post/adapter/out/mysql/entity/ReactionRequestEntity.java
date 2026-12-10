package com.louiekury.board.post.adapter.out.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "reaction_request")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReactionRequestEntity {
    // 대기 중인 접수에는 nil UUID, 처리된 접수에는 실제 처리 배치의 UUID를 기록한다.
    public static final String PENDING = "00000000-0000-0000-0000-000000000000";

    @EmbeddedId
    private ReactionRequestId reactionRequestId;

    @Column(name = "batch_id", nullable = false, columnDefinition = "CHAR(36)")
    private String batchId;

    public ReactionRequestEntity(ReactionRequestId reactionRequestId) {
        this.reactionRequestId = reactionRequestId;
        this.batchId = PENDING;
    }
}
