package com.louiekury.board.category.domain.model;

import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class CategoryDomain {

    // 게시글이 참조하는 식별자이므로 이름이 바뀌어도 유지한다.
    private final String categoryUuid;
    private String name;

    public static CategoryDomain create(String name) {
        validateName(name);
        return new CategoryDomain(UUID.randomUUID().toString(), name);
    }

    public static CategoryDomain fromPersistence(String categoryUuid, String name) {
        return new CategoryDomain(categoryUuid, name);
    }

    public void rename(String name) {
        validateName(name);
        this.name = name;
    }

    private static void validateName(String name) {
        if (name == null || name.isBlank() || name.codePointCount(0, name.length()) > 100) {
            throw new IllegalArgumentException("카테고리 이름은 공백이 아닌 1~100자여야 합니다.");
        }
    }
}
