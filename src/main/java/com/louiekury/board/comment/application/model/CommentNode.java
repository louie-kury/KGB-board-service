package com.louiekury.board.comment.application.model;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class CommentNode {

    private final long id;
    private final String uuid;
    private final int depth;
    private final String owner;
    private final boolean deleted;

    public static CommentNode of(long id, String uuid, int depth, String owner, boolean deleted) {
        return CommentNode.builder()
            .id(id)
            .uuid(uuid)
            .depth(depth)
            .owner(owner)
            .deleted(deleted)
            .build();
    }
}
