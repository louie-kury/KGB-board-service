package com.louiekury.board.board.application.updateboard;

import java.util.UUID;
import com.louiekury.board.board.application.model.BoardResult;

public interface UpdateBoardUseCase {

    BoardResult updateBoard(UUID boardId, String name);
}
