package com.louiekury.board.post.adapter.in.web.vo;

import java.util.List;
import lombok.Value;

@Value
public class PostPageResponseVo {

    List<PostSummaryResponseVo> content;
    int page;
    int size;
    long totalElements;
    int totalPages;
    boolean hasNext;
}
