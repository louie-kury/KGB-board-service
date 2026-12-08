package com.louiekury.board.board.domain.model;

import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class BoardDomain {

    private final String boardUuid;
    private final String name;

    public static BoardDomain create(String name) {
        validateName(name);
        return new BoardDomain(UUID.randomUUID().toString(), name);
    }

    public static void validateName(String name) {
        if (name == null || name.isBlank() || name.length() > 100) {
            throw new IllegalArgumentException("게시판 이름은 공백이 아닌 1~100자여야 합니다.");
        }
    }

    public static BoardDomain fromPersistence(String boardUuid, String name) {
        return new BoardDomain(boardUuid, name);
    }
}
