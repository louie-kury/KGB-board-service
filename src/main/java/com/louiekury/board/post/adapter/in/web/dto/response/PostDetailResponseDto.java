package com.louiekury.board.post.adapter.in.web.dto.response;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.louiekury.board.global.web.response.MediaResponseDto;
import com.louiekury.board.post.application.model.PostDetailResult;
import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@Builder(access = AccessLevel.PRIVATE)
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PostDetailResponseDto {
    @JsonUnwrapped
    private final PostListItemResponseDto post;
    private final String content;
    private final List<MediaResponseDto> media;

    public static PostDetailResponseDto from(PostDetailResult result) {
        return PostDetailResponseDto.builder()
            .post(PostListItemResponseDto.from(result.getPost()))
            .content(result.getContent())
            .media(List.of())
            .build();
    }
}
