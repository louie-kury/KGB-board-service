package com.louiekury.board.post.adapter.in.web.vo;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import java.util.List;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class PostDetailResponseVo {

    @JsonUnwrapped
    private final PostSummaryResponseVo summary;
    private final String content;
    private final List<?> media = List.of();
}
