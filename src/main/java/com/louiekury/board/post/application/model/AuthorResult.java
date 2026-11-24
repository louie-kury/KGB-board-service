package com.louiekury.board.post.application.model;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class AuthorResult {

    private final String memberId;
    private final String nickname;
    private final MediaReference profileMedia;

    public static AuthorResult of(String memberId, String nickname, MediaReference profileMedia) {
        return AuthorResult.builder()
            .memberId(memberId)
            .nickname(nickname)
            .profileMedia(profileMedia)
            .build();
    }
}
