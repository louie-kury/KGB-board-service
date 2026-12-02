package com.louiekury.board.board.application.port.in.query;

import com.louiekury.board.board.application.port.in.dto.BoardResultDto;
import java.util.List;

public interface GetBoardsUseCase {

    List<BoardResultDto> getBoards();
}
