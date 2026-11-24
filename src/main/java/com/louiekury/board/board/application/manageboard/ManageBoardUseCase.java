package com.louiekury.board.board.application.manageboard;

import com.louiekury.board.board.application.model.BoardResult;
import java.util.UUID;
public interface ManageBoardUseCase {
    BoardResult rename(UUID boardId, String name);

    void delete(UUID boardId);
}
