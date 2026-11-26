package com.louiekury.board.board.application.updateboard;

import java.util.UUID;
import com.louiekury.board.board.application.model.BoardResult;
import com.louiekury.board.board.application.port.out.ManageBoardPort;
import com.louiekury.board.board.application.manageboard.BoardNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdateBoardService implements UpdateBoardUseCase {
    private final ManageBoardPort port;

    @Override
    @Transactional
    public BoardResult updateBoard(UUID boardId, String name) {
        return port.rename(boardId, name).map(BoardResult::from)
            .orElseThrow(BoardNotFoundException::new);
    }
}
