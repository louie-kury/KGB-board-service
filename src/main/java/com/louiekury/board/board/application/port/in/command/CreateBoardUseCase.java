package com.louiekury.board.board.application.port.in.command;

import com.louiekury.board.board.application.port.in.dto.BoardCreateRequestDto;
import com.louiekury.board.board.application.port.in.dto.BoardResultDto;

public interface CreateBoardUseCase {

    BoardResultDto createBoard(BoardCreateRequestDto boardCreateRequestDto);
}
