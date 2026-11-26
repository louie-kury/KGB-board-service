package com.louiekury.board.comment.adapter.in.web.dto.response;

import com.louiekury.board.comment.application.model.CommentPageResult;

import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class CommentPageResponseDto {

    private final List<CommentResponseDto> content;
    private final int page;
    private final int size;
    private final long totalElements;
    private final long totalPages;
    private final boolean hasNext;

    public static CommentPageResponseDto from(CommentPageResult result) {
        return CommentPageResponseDto.builder()
            .content(result.getContent().stream().map(CommentResponseDto::from).toList())
            .page(result.getPage())
            .size(result.getSize())
            .totalElements(result.getTotalElements())
            .totalPages(result.getTotalPages())
            .hasNext(result.isHasNext())
            .build();
    }
}
