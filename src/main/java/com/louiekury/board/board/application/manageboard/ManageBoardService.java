package com.louiekury.board.board.application.manageboard;

import com.louiekury.board.board.application.model.BoardResult;
import com.louiekury.board.board.application.port.out.ManageBoardPort;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@RequiredArgsConstructor
@Transactional
public class ManageBoardService implements ManageBoardUseCase {

    private final ManageBoardPort port;

    @Override
    public BoardResult rename(UUID boardId, String name) {
        return port.rename(boardId, name).map(BoardResult::from)
            .orElseThrow(BoardNotFoundException::new);
    }

    @Override
    public void delete(UUID boardId) {
        if (!port.delete(boardId)) {
            throw new BoardNotFoundException();
        }
    }
}
