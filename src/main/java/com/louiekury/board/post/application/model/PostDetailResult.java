package com.louiekury.board.post.application.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class PostDetailResult {
    private final PostListItemResult post;
    private final String content;
}
