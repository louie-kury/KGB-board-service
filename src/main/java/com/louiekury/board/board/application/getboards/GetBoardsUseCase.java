package com.louiekury.board.board.application.getboards;

import java.util.List;
import com.louiekury.board.board.application.model.BoardResult;

public interface GetBoardsUseCase {

    List<BoardResult> getBoards();
}
