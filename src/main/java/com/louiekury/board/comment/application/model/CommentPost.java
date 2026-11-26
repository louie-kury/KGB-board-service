package com.louiekury.board.comment.application.model;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class CommentPost {

    private final long id;
    private final String uuid;
    private final String owner;

    public static CommentPost of(long id, String uuid, String owner) {
        return CommentPost.builder()
            .id(id)
            .uuid(uuid)
            .owner(owner)
            .build();
    }
}
