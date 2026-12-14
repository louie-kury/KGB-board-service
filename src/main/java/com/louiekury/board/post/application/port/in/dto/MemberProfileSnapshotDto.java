package com.louiekury.board.post.application.port.in.dto;

import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class MemberProfileSnapshotDto {
    private final UUID eventId;
    private final UUID memberUuid;
    private final Instant occurredAt;
    private final String nickname;
    private final UUID profileMediaId;
    private final boolean withdrawn;
}
