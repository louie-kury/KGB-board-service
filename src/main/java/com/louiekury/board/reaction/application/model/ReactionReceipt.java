package com.louiekury.board.reaction.application.model;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class ReactionReceipt {

    private final String requestId;
    private final boolean requestedLiked;

    public static ReactionReceipt of(String requestId, boolean requestedLiked) {
        return ReactionReceipt.builder()
            .requestId(requestId)
            .requestedLiked(requestedLiked)
            .build();
    }
}
