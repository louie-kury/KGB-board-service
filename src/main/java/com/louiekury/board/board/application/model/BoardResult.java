package com.louiekury.board.board.application.model;

import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import com.louiekury.board.board.domain.Board;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class BoardResult {

    private final UUID boardId;
    private final String name;

    public static BoardResult from(Board board) {
        return BoardResult.builder()
            .boardId(board.getUuid())
            .name(board.getName())
            .build();
    }
}
