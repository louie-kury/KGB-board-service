package com.louiekury.board.comment.adapter.in.web.dto.response;

import com.louiekury.board.comment.application.model.CommentResult;
import com.louiekury.board.global.web.response.AuthorResponseDto;
import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class CommentResponseDto {

    private final String commentId;
    private final String postId;
    private final String parentCommentId;
    private final int depth;
    private final AuthorResponseDto author;
    private final String content;
    private final boolean deleted;
    private final long likeCount;
    private final long replyCount;
    private final Boolean likedByMe;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    public static CommentResponseDto from(CommentResult result) {
        return CommentResponseDto.builder()
            .commentId(result.getCommentId())
            .postId(result.getPostId())
            .parentCommentId(result.getParentCommentId())
            .depth(result.getDepth())
            .author(AuthorResponseDto.from(result.getAuthor()))
            .content(result.getContent())
            .deleted(result.isDeleted())
            .likeCount(result.getLikeCount())
            .replyCount(result.getReplyCount())
            .likedByMe(result.getLikedByMe())
            .createdAt(result.getCreatedAt())
            .updatedAt(result.getUpdatedAt())
            .build();
    }
}
