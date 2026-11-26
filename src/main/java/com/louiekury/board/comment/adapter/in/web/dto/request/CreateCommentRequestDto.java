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
public class CreateCommentRequestDto {

    @NotBlank
    private final String content;
    private final String parentCommentId;

    @JsonCreator
    public static CreateCommentRequestDto of(@JsonProperty("content") String content, @JsonProperty("parentCommentId") String parentCommentId) {
        return CreateCommentRequestDto.builder().content(content).parentCommentId(parentCommentId).build();
    }
}
