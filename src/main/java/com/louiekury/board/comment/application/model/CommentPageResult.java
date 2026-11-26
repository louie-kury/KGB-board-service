package com.louiekury.board.comment.application.model;

import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class CommentPageResult {

    private final List<CommentResult> content;
    private final int page;
    private final int size;
    private final long totalElements;
    private final long totalPages;
    private final boolean hasNext;

    public static CommentPageResult of(List<CommentResult> content, int page, int size, long totalElements, long totalPages, boolean hasNext) {
        return CommentPageResult.builder()
            .content(content)
            .page(page)
            .size(size)
            .totalElements(totalElements)
            .totalPages(totalPages)
            .hasNext(hasNext)
            .build();
    }
}
