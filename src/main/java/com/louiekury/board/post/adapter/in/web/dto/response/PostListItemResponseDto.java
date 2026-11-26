package com.louiekury.board.post.adapter.in.web.dto.response;

import com.louiekury.board.global.web.response.AuthorResponseDto;
import com.louiekury.board.post.application.model.PostListItemResult;
import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class PostListItemResponseDto {

    private final String postId;
    private final String boardId;
    private final CategoryResponseDto category;
    private final String title;
    private final AuthorResponseDto author;
    private final long likeCount;
    private final long viewCount;
    private final long commentCount;
    private final Boolean likedByMe;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    public static PostListItemResponseDto from(PostListItemResult result) {
        return PostListItemResponseDto.builder()
            .postId(result.getPostId())
            .boardId(result.getBoardId())
            .category(CategoryResponseDto.from(result.getCategory()))
            .title(result.getTitle())
            .author(AuthorResponseDto.from(result.getAuthor()))
            .likeCount(result.getLikeCount())
            .viewCount(result.getViewCount())
            .commentCount(result.getCommentCount())
            .likedByMe(result.getLikedByMe())
            .updatedAt(result.getUpdatedAt())
            .createdAt(result.getCreatedAt())
            .build();
    }
}
