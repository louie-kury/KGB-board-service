package com.louiekury.board.board.application.createboard;

import com.louiekury.board.board.application.model.BoardResult;

public interface CreateBoardUseCase {
    BoardResult createBoard(String name);
}
