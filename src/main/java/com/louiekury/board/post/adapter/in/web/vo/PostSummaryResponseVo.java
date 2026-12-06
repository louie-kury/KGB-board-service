package com.louiekury.board.post.adapter.in.web.vo;

import java.time.OffsetDateTime;
import lombok.Value;

@Value
public class PostSummaryResponseVo {

    String postUuid;
    String boardUuid;
    Category category;
    String title;
    Author author;
    OffsetDateTime createdAt;
    OffsetDateTime updatedAt;

    @Value
    public static class Category {
        String categoryUuid;
        String name;
    }

    @Value
    public static class Author {
        String memberUuid;
        String nickname;
        Object profileMedia;
    }
}
