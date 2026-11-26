package com.louiekury.board.post.adapter.in.web.dto.response;

import com.louiekury.board.post.application.model.CategoryResult;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@Builder(access = AccessLevel.PRIVATE)
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CategoryResponseDto {
    private final String categoryId;
    private final String name;

    public static CategoryResponseDto from(CategoryResult category) {
        return CategoryResponseDto.builder().categoryId(category.getCategoryId()).name(category.getName()).build();
    }
}
