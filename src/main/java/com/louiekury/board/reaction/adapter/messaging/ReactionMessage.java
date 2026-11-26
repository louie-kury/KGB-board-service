package com.louiekury.board.reaction.adapter.messaging;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.louiekury.board.reaction.application.model.ReactionCommand;
import com.louiekury.board.reaction.application.model.ReactionTarget;
import lombok.Value;

@Value
public class ReactionMessage {
    ReactionTarget target;
    String uuid;
    String memberId;
    String actorRole;
    String requestId;
    boolean liked;

    @JsonCreator
    public ReactionMessage(@JsonProperty("target") ReactionTarget target,
            @JsonProperty("uuid") String uuid,
            @JsonProperty("memberId") String memberId,
            @JsonProperty("actorRole") String actorRole,
            @JsonProperty("requestId") String requestId,
            @JsonProperty(value = "liked", required = true) Boolean liked) {
        this.target = target;
        this.uuid = uuid;
        this.memberId = memberId;
        this.actorRole = actorRole;
        this.requestId = requestId;
        this.liked = java.util.Objects.requireNonNull(liked, "liked");
    }

    private static boolean validId(String value) {
        return value != null && !value.isBlank() && value.length() <= 36
            && value.chars().allMatch(c -> c >= 33 && c <= 126);
    }

    public boolean isValid() {
        return target != null && validId(uuid) && validId(memberId)
            && requestId != null && !requestId.isEmpty() && requestId.length() <= 128
            && requestId.chars().allMatch(c -> c >= 33 && c <= 126)
            && (actorRole == null || "VETERINARIAN".equals(actorRole) || "CAREGIVER".equals(actorRole));
    }

    public ReactionCommand toCommand() {
        return ReactionCommand.of(target, uuid, memberId, actorRole, requestId, liked);
    }
}
