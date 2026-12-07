package com.louiekury.board.post.adapter.in.web.vo;

import java.time.OffsetDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public final class PostSummaryResponseVo {

    private final String postUuid;
    private final String boardUuid;
    private final CategoryResponseVo category;
    private final String title;
    private final AuthorResponseVo author;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

}
