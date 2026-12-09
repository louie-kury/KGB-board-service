package com.louiekury.board.board.application.port.out;

import com.louiekury.board.board.domain.model.BoardDomain;
import java.util.List;

public interface BoardQueryPort {

    List<BoardDomain> getBoards();

    boolean existsByUuid(String boardUuid);
}
