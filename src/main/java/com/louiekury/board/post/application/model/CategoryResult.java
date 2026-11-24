package com.louiekury.board.post.application.model;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class CategoryResult {

    private final String categoryId;
    private final String name;

    public static CategoryResult of(String categoryId, String name) {
        return CategoryResult.builder()
            .categoryId(categoryId)
            .name(name)
            .build();
    }
}
