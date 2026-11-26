package com.louiekury.board.comment.adapter.out.persistence;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "outbox")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class CommentOutboxJpaEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(columnDefinition = "char(36)")
    private String eventId;
    private String eventType;
    @Column(columnDefinition = "char(36)")
    private String aggregateUuid;
    @Column(columnDefinition = "json")
    private String payload;
    private LocalDateTime occurredAt;

    CommentOutboxJpaEntity(String eventId, String eventType, String aggregateUuid, String payload) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.aggregateUuid = aggregateUuid;
        this.payload = payload;
        this.occurredAt = LocalDateTime.now(ZoneOffset.UTC);
    }
}
