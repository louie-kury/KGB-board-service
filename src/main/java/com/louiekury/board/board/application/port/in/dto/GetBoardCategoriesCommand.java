package com.louiekury.board.board.application.port.in.dto;

import java.util.UUID;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class GetBoardCategoriesCommand {

    @NonNull
    private final UUID boardUuid;
}
