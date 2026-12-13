package com.louiekury.board.post.adapter.out.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.json.JsonMapper;

@Getter
@Entity
@DynamicUpdate
@Table(name = "outbox")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PostLikeOutboxEntity {
    public static final String TYPE = "board.post-like.confirmed";
    private static final DateTimeFormatter UTC_MICROS = new DateTimeFormatterBuilder().appendInstant(6).toFormatter();

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 36, columnDefinition = "CHAR(36)")
    private String eventId;

    @Column(nullable = false, length = 100)
    private String eventType;

    @Column(nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String aggregateUuid;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "JSON")
    private String payload;

    @Column(nullable = false)
    private LocalDateTime occurredAt;
    private LocalDateTime publishedAt;

    public PostLikeOutboxEntity(PostEntity postEntity, String actorUuid, JsonMapper jsonMapper) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        eventId = UUID.randomUUID().toString();
        eventType = TYPE;
        aggregateUuid = postEntity.getUuid();
        occurredAt = LocalDateTime.ofInstant(now, ZoneOffset.UTC);
        payload = jsonMapper.writeValueAsString(Map.of(
                "eventId", eventId,
                "eventType", eventType,
                "aggregateUuid", aggregateUuid,
                "occurredAt", UTC_MICROS.format(now),
                "payload", Map.of("actorUuid", actorUuid, "authorUuid", postEntity.getAuthorUuid())));
    }

    public void markPublished() {
        publishedAt = LocalDateTime.now(ZoneOffset.UTC);
    }
}
