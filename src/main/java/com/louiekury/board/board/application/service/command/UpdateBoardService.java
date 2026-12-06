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

    private final BoardRepositoryPort boardRepository;

    public UpdateBoardService(BoardRepositoryPort boardRepository) {
        this.boardRepository = boardRepository;
    }

    @Override
    @Transactional
    public BoardResultDto updateBoard(String uuid, BoardUpdateRequestDto request) {
        String name = request.getName();
        BoardDomain.validateName(name);
        BoardDomain board = boardRepository.updateName(uuid, name)
                .orElseThrow(BoardNotFoundException::new);
        return new BoardResultDto(board.getBoardUuid(), board.getName());
    }
}
