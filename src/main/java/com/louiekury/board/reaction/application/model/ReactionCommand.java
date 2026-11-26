package com.louiekury.board.reaction.application.model;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class ReactionCommand {

    private final ReactionTarget target;
    private final String uuid;
    private final String memberId;
    private final String actorRole;
    private final String requestId;
    private final boolean liked;

    public String key() {
        return target + ":" + uuid + ":" + memberId;
    }

    public static ReactionCommand of(ReactionTarget target, String uuid, String memberId, String actorRole, String requestId, boolean liked) {
        return ReactionCommand.builder()
            .target(target)
            .uuid(uuid)
            .memberId(memberId)
            .actorRole(actorRole)
            .requestId(requestId)
            .liked(liked)
            .build();
    }
}
