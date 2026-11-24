package com.louiekury.board.post.application.model;

import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class PostResult {

    private final String postId;
    private final String boardId;
    private final CategoryResult category;
    private final String title;
    private final String content;
    private final AuthorResult author;
    private final OffsetDateTime createdAt;

    public static PostResult of(String postId, String boardId, CategoryResult category,
                                String title, String content, AuthorResult author, OffsetDateTime createdAt) {
        return PostResult.builder()
            .postId(postId)
            .boardId(boardId)
            .category(category)
            .title(title)
            .content(content)
            .author(author)
            .createdAt(createdAt)
            .build();
    }
}
