package com.louiekury.board.post.adapter.in.web.vo;

import java.time.OffsetDateTime;
import lombok.Value;

@Value
public class PostSummaryResponseVo {

    String postId;
    String boardId;
    Category category;
    String title;
    Author author;
    OffsetDateTime createdAt;
    OffsetDateTime updatedAt;

    @Value
    public static class Category {
        String categoryId;
        String name;
    }

    @Value
    public static class Author {
        String memberId;
        String nickname;
        Object profileMedia;
    }
}
