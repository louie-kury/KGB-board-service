package com.louiekury.board.board.application.port.out;

import com.louiekury.board.board.domain.Board;
import java.util.Optional;
import java.util.UUID;
public interface ManageBoardPort {
    Optional<Board> rename(UUID boardId, String name);

    boolean delete(UUID boardId);
}
