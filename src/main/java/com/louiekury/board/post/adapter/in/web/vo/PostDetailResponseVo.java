package com.louiekury.board.post.adapter.in.web.vo;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class PostDetailResponseVo {

    @JsonUnwrapped
    private final PostSummaryResponseVo postSummaryResponseVo;
    private final String content;
}
