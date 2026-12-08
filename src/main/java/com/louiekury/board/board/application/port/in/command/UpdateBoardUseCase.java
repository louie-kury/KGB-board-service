package com.louiekury.board.board.application.port.in.command;

import com.louiekury.board.board.application.port.in.dto.BoardUpdateRequestDto;
import com.louiekury.board.board.application.port.in.dto.BoardResultDto;

public interface UpdateBoardUseCase {

    BoardResultDto updateBoard(String boardUuid, BoardUpdateRequestDto boardUpdateRequestDto);
}
