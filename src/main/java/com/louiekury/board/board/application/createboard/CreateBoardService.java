package com.louiekury.board.board.application.createboard;

import com.louiekury.board.board.application.model.BoardResult;
import com.louiekury.board.board.application.port.out.CreateBoardPort;
import com.louiekury.board.board.domain.Board;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreateBoardService implements CreateBoardUseCase {

    private final CreateBoardPort createBoardPort;

    @Override
    @Transactional
    public BoardResult createBoard(String name) {
        Board board = new Board(UUID.randomUUID(), name);
        createBoardPort.save(board);
        return BoardResult.from(board);
    }
}
