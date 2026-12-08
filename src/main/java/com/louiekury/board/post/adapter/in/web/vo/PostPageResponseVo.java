package com.louiekury.board.post.adapter.in.web.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.Value;

@Value
public class PostPageResponseVo {
    @JsonProperty("content")
    List<GetPostSummaryResponseVo> getPostSummaryResponseVoList;
    int page;
    int size;
    long totalElements;
    int totalPages;
    boolean hasNext;
}
