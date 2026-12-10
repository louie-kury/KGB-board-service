package com.louiekury.board.board.application.service.command;

import com.louiekury.board.board.application.port.in.command.UpdateBoardUseCase;
import com.louiekury.board.board.application.port.in.dto.BoardUpdateRequestDto;
import com.louiekury.board.board.application.port.in.dto.BoardResultDto;
import com.louiekury.board.board.application.port.out.BoardRepositoryPort;
import com.louiekury.board.board.domain.exception.BoardNotFoundException;
import com.louiekury.board.board.domain.model.BoardDomain;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdateBoardService implements UpdateBoardUseCase {

    private final BoardRepositoryPort boardRepositoryPort;

    public UpdateBoardService(BoardRepositoryPort boardRepositoryPort) {
        this.boardRepositoryPort = boardRepositoryPort;
    }

    @Override
    @Transactional
    public BoardResultDto updateBoard(String boardUuid, BoardUpdateRequestDto boardUpdateRequestDto) {
        String name = boardUpdateRequestDto.getName();
        BoardDomain.validateName(name);
        BoardDomain boardDomain = boardRepositoryPort.updateName(boardUuid, name)
                .orElseThrow(BoardNotFoundException::new);
        return new BoardResultDto(boardDomain.getBoardUuid(), boardDomain.getName());
    }
}
