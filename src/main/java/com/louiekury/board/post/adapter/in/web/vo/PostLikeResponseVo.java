package com.louiekury.board.post.adapter.in.web.vo;

import java.util.UUID;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class PostLikeResponseVo {
    private final UUID requestUuid;
    private final boolean requestedLiked;
}
