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

    private final BoardRepositoryPort boardRepository;

    public CreateBoardService(BoardRepositoryPort boardRepository) {
        this.boardRepository = boardRepository;
    }

    @Override
    @Transactional
    public BoardResultDto createBoard(BoardCreateRequestDto request) {
        BoardDomain board = BoardDomain.create(request.getName());
        if (boardRepository.existsByName(board.getName())) {
            throw new BoardNameAlreadyExistsException();
        }
        boardRepository.save(board);
        return new BoardResultDto(board.getBoardUuid(), board.getName());
    }

}
