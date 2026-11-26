package com.louiekury.board.comment.adapter.in.web.dto.request;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class UpdateCommentRequestDto {

    @NotBlank
    private final String content;

    @JsonCreator
    public static UpdateCommentRequestDto of(@JsonProperty("content") String content) {
        return UpdateCommentRequestDto.builder().content(content).build();
    }
}
