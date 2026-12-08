package com.louiekury.board.post.adapter.in.web.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.OffsetDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public final class PostSummaryResponseVo {

    private final String postUuid;
    private final String boardUuid;
    @JsonProperty("category")
    private final CategoryResponseVo categoryResponseVo;
    private final String title;
    @JsonProperty("author")
    private final AuthorResponseVo authorResponseVo;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

}
