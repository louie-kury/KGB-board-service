package com.louiekury.board.post.application.getposts;

import com.louiekury.board.post.application.model.PostListItemResult;
import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class PostPageResult {

    private final List<PostListItemResult> content;
    private final int page;
    private final int size;
    private final long totalElements;
    private final long totalPages;
    private final boolean hasNext;

    public static PostPageResult of(List<PostListItemResult> content, int page, int size, long totalElements, long totalPages, boolean hasNext) {
        return PostPageResult.builder()
            .content(content)
            .page(page)
            .size(size)
            .totalElements(totalElements)
            .totalPages(totalPages)
            .hasNext(hasNext)
            .build();
    }
}
