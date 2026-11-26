package com.louiekury.board.global.web.response;

import com.louiekury.board.post.application.model.AuthorResult;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class AuthorResponseDto {
    private final String memberId;
    private final String nickname;
    private final MediaResponseDto profileMedia;

    public static AuthorResponseDto from(AuthorResult result) {
        if (result == null) {
            return null;
        }
        return AuthorResponseDto.builder()
            .memberId(result.getMemberId())
            .nickname(result.getNickname())
            .profileMedia(MediaResponseDto.from(result.getProfileMedia()))
            .build();
    }
}
