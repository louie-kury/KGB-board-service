package com.louiekury.board.post.adapter.in.web.vo;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class GetPostSummaryResponseVo {

    @JsonUnwrapped
    private final PostSummaryResponseVo postSummaryResponseVo;
    private final long viewCount;
    private final long likeCount;
    private final long commentCount;
    @Schema(types = {"boolean", "null"}, description = "비회원은 null, 회원은 본인의 좋아요 여부")
    private final Boolean likedByMe;
}
