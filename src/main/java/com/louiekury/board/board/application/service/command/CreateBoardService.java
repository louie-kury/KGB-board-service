package com.louiekury.board.board.application.service.command;

import com.louiekury.board.board.application.port.in.command.CreateBoardUseCase;
import com.louiekury.board.board.application.port.in.dto.BoardCreateRequestDto;
import com.louiekury.board.board.application.port.in.dto.BoardResultDto;
import com.louiekury.board.board.application.port.out.BoardRepositoryPort;
import com.louiekury.board.board.domain.exception.BoardNameAlreadyExistsException;
import com.louiekury.board.board.domain.model.BoardDomain;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateBoardService implements CreateBoardUseCase {

    private final BoardRepositoryPort boardRepositoryPort;

    public CreateBoardService(BoardRepositoryPort boardRepositoryPort) {
        this.boardRepositoryPort = boardRepositoryPort;
    }

    @Override
    @Transactional
    public BoardResultDto createBoard(BoardCreateRequestDto boardCreateRequestDto) {
        BoardDomain boardDomain = BoardDomain.create(boardCreateRequestDto.getName());
        if (boardRepositoryPort.existsByName(boardDomain.getName())) {
            throw new BoardNameAlreadyExistsException();
        }
        boardRepositoryPort.save(boardDomain);
        return new BoardResultDto(boardDomain.getBoardUuid(), boardDomain.getName());
    }

}
