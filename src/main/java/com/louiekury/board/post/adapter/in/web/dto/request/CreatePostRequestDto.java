package com.louiekury.board.post.adapter.in.web.dto.request;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class CreatePostRequestDto {

    @NotBlank
    private final String boardId;
    @NotBlank
    private final String categoryId;
    @NotBlank
    private final String title;
    @NotBlank
    private final String content;
    private final List<@NotBlank String> mediaIds;

    @JsonCreator
    public static CreatePostRequestDto of(@JsonProperty("boardId") String boardId,
                                          @JsonProperty("categoryId") String categoryId,
                                          @JsonProperty("title") String title,
                                          @JsonProperty("content") String content,
                                          @JsonProperty("mediaIds") List<String> mediaIds) {
        return CreatePostRequestDto.builder()
            .boardId(boardId)
            .categoryId(categoryId)
            .title(title)
            .content(content)
            .mediaIds(mediaIds)
            .build();
    }
}
