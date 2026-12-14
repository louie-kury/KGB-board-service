package com.louiekury.board.post.adapter.in.kafka;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

@Getter
@JsonIgnoreProperties(ignoreUnknown = true)
public class MemberNicknameEvent {
    private UUID eventId;
    private String eventType;
    private UUID aggregateUuid;
    private Instant occurredAt;
    private Payload payload;

    @Getter
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Payload {
        private String nickname;
        private UUID profileMediaId;
    }
}
