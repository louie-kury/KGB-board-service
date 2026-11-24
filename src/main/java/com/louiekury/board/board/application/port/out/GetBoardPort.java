package com.louiekury.board.board.application.port.out;

import com.louiekury.board.board.domain.Board;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GetBoardPort {
    List<Board> getBoards();

    Optional<Board> getBoardByUuid(UUID uuid);
}
