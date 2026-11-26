package com.louiekury.board.comment.application.model;

import java.time.OffsetDateTime;
import com.louiekury.board.post.application.model.AuthorResult;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class CommentResult {

    private final String commentId;
    private final String postId;
    private final String parentCommentId;
    private final int depth;
    private final AuthorResult author;
    private final String content;
    private final boolean deleted;
    private final long likeCount;
    private final long replyCount;
    private final Boolean likedByMe;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    public static CommentResult of(String commentId, String postId, String parentCommentId, int depth, AuthorResult author, String content, boolean deleted, long likeCount, long replyCount, Boolean likedByMe, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        return CommentResult.builder()
            .commentId(commentId)
            .postId(postId)
            .parentCommentId(parentCommentId)
            .depth(depth)
            .author(author)
            .content(content)
            .deleted(deleted)
            .likeCount(likeCount)
            .replyCount(replyCount)
            .likedByMe(likedByMe)
            .createdAt(createdAt)
            .updatedAt(updatedAt)
            .build();
    }
}
