package com.louiekury.board.board.application.service.command;

import com.louiekury.board.board.application.port.in.command.DeleteBoardUseCase;
import com.louiekury.board.board.application.port.out.BoardRepositoryPort;
import com.louiekury.board.board.domain.exception.BoardNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeleteBoardService implements DeleteBoardUseCase {

    private final BoardRepositoryPort boardRepositoryPort;

    public DeleteBoardService(BoardRepositoryPort boardRepositoryPort) {
        this.boardRepositoryPort = boardRepositoryPort;
    }

    @Override
    @Transactional
    public void deleteBoard(String boardUuid) {
        if (!boardRepositoryPort.deleteByUuid(boardUuid)) {
            throw new BoardNotFoundException();
        }
    }
}
