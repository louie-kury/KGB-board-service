package com.louiekury.board.board.application.service.query;

import com.louiekury.board.board.application.port.in.dto.BoardResultDto;
import com.louiekury.board.board.application.port.in.query.GetBoardsUseCase;
import com.louiekury.board.board.application.port.out.BoardQueryPort;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetBoardsService implements GetBoardsUseCase {

    private final BoardQueryPort boardQueryPort;

    public GetBoardsService(BoardQueryPort boardQueryPort) {
        this.boardQueryPort = boardQueryPort;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BoardResultDto> getBoards() {
        return boardQueryPort.getBoards().stream()
                .map(boardDomain -> new BoardResultDto(boardDomain.getBoardUuid(), boardDomain.getName()))
                .toList();
    }
}
