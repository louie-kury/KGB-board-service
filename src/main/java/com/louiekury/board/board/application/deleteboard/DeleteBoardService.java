package com.louiekury.board.board.application.deleteboard;

import java.util.UUID;
import com.louiekury.board.board.application.port.out.ManageBoardPort;
import com.louiekury.board.board.application.manageboard.BoardNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeleteBoardService implements DeleteBoardUseCase {
    private final ManageBoardPort port;

    @Override
    @Transactional
    public void deleteBoard(UUID boardId) {
        if (!port.delete(boardId)) {
            throw new BoardNotFoundException();
        }
    }
}
