package com.louiekury.board.board.application.service.command;

import com.louiekury.board.board.application.port.in.command.DeleteBoardUseCase;
import com.louiekury.board.board.application.port.out.BoardRepositoryPort;
import com.louiekury.board.board.domain.exception.BoardNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeleteBoardService implements DeleteBoardUseCase {

    private final BoardRepositoryPort boardRepository;

    public DeleteBoardService(BoardRepositoryPort boardRepository) {
        this.boardRepository = boardRepository;
    }

    @Override
    @Transactional
    public void deleteBoard(String uuid) {
        if (!boardRepository.deleteByUuid(uuid)) {
            throw new BoardNotFoundException();
        }
    }
}
