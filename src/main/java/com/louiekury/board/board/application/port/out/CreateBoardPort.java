package com.louiekury.board.board.application.port.out;

import com.louiekury.board.board.domain.Board;

public interface CreateBoardPort {
    void save(Board board);
}
