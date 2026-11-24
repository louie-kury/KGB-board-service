package com.louiekury.board.board.application.getboards;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.louiekury.board.board.application.model.BoardResult;
import com.louiekury.board.board.application.port.out.GetBoardPort;

@Service
@RequiredArgsConstructor
public class GetBoardsService implements GetBoardsUseCase {

    private final GetBoardPort getBoardPort;

    @Override
    @Transactional(readOnly = true)
    public List<BoardResult> getBoards() {
        return getBoardPort.getBoards().stream()
            .map(BoardResult::from)
            .toList();
    }
}
