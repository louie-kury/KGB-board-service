package com.louiekury.board.post.adapter.in.web.dto.response;

import com.louiekury.board.post.application.getposts.PostPageResult;
import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class PostPageResponseDto {

    private final List<PostListItemResponseDto> content;
    private final int page;
    private final int size;
    private final long totalElements;
    private final long totalPages;
    private final boolean hasNext;

    public static PostPageResponseDto from(PostPageResult result) {
        return PostPageResponseDto.builder()
            .content(result.getContent().stream().map(PostListItemResponseDto::from).toList())
            .page(result.getPage())
            .size(result.getSize())
            .totalElements(result.getTotalElements())
            .totalPages(result.getTotalPages())
            .hasNext(result.isHasNext())
            .build();
    }
}
