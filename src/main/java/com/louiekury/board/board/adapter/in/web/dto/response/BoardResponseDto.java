package com.louiekury.board.board.adapter.in.web.dto.response;

import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import com.louiekury.board.board.application.model.BoardResult;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class BoardResponseDto {

    private final UUID boardId;
    private final String name;

    public static BoardResponseDto from(BoardResult result) {
        return BoardResponseDto.builder()
            .boardId(result.getBoardId())
            .name(result.getName())
            .build();
    }
}
