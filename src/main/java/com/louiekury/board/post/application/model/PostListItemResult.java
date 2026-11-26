package com.louiekury.board.post.application.model;

import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PostListItemResult {
    private final String postId;
    private final String boardId;
    private final CategoryResult category;
    private final String title;
    private final AuthorResult author;
    private final long likeCount;
    @lombok.With
    private final long viewCount;
    private final long commentCount;
    private final Boolean likedByMe;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    public static PostListItemResult of(String postId,
            String boardId,
            CategoryResult category,
            String title,
            AuthorResult author,
            long likeCount,
            long viewCount,
            long commentCount,
            Boolean likedByMe,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt) {
        return new PostListItemResult(postId, boardId, category, title, author,
            likeCount, viewCount, commentCount, likedByMe, createdAt, updatedAt);
    }
}
