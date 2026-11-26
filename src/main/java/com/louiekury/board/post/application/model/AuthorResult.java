package com.louiekury.board.post.application.model;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class AuthorResult {

    @Getter(AccessLevel.NONE)
    private final String actorRole;
    private final String memberId;
    private final String nickname;
    private final MediaReference profileMedia;

    public String actorRole() {
        return actorRole;
    }

    public static AuthorResult of(String memberId, String nickname, MediaReference profileMedia) {
        return of(memberId, nickname, profileMedia, null);
    }

    public static AuthorResult of(String memberId, String nickname, MediaReference profileMedia, String actorRole) {
        return AuthorResult.builder()
            .actorRole(actorRole)
            .memberId(memberId)
            .nickname(nickname)
            .profileMedia(profileMedia)
            .build();
    }
}
