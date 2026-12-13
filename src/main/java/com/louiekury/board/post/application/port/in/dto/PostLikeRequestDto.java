package com.louiekury.board.post.application.port.in.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

@Getter
public class PostLikeRequestDto {

    private final UUID postUuid;
    private final UUID actorUuid;
    private final UUID requestUuid;
    private final boolean requestedLiked;

    @JsonCreator
    public PostLikeRequestDto(@JsonProperty("postUuid") UUID postUuid, @JsonProperty("actorUuid") UUID actorUuid,
                              @JsonProperty("requestUuid") UUID requestUuid, @JsonProperty("requestedLiked") Boolean requestedLiked) {
        this.postUuid = Objects.requireNonNull(postUuid);
        this.actorUuid = Objects.requireNonNull(actorUuid);
        this.requestUuid = Objects.requireNonNull(requestUuid);
        this.requestedLiked = Objects.requireNonNull(requestedLiked);
    }
}
