package com.louiekury.board.post.adapter.in.web.dto.response;

import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.post.application.model.CategoryResult;
import com.louiekury.board.post.application.model.MediaReference;
import com.louiekury.board.post.application.model.PostResult;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class PostResponseDto {

    private final String postId;
    private final String boardId;
    private final CategoryResult category;
    private final String title;
    private final AuthorResult author;
    private final int likeCount;
    private final int viewCount;
    private final int commentCount;
    private final boolean likedByMe;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;
    private final String content;
    private final List<MediaReference> media;

    public static PostResponseDto from(PostResult result) {
        return PostResponseDto.builder()
            .postId(result.getPostId())
            .boardId(result.getBoardId())
            .category(result.getCategory())
            .title(result.getTitle())
            .author(result.getAuthor())
            .viewCount(1)
            .createdAt(result.getCreatedAt())
            .content(result.getContent())
            .media(List.of())
            .build();
    }
}
