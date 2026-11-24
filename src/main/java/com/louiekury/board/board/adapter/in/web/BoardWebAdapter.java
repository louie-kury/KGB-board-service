package com.louiekury.board.board.adapter.in.web;

import com.louiekury.board.board.adapter.in.web.dto.response.BoardResponseDto;
import com.louiekury.board.board.application.createboard.CreateBoardUseCase;
import com.louiekury.board.board.application.getboards.GetBoardsUseCase;
import com.louiekury.board.board.application.manageboard.ManageBoardUseCase;
import com.louiekury.board.global.web.response.ApiResponse;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
@Component
@RequiredArgsConstructor
public class BoardWebAdapter {

    private final GetBoardsUseCase getBoardsUseCase;
    private final CreateBoardUseCase createBoardUseCase;
    private final ManageBoardUseCase manageBoardUseCase;

    public ResponseEntity<ApiResponse<List<BoardResponseDto>>> getBoards() {
        List<BoardResponseDto> boards = getBoardsUseCase.getBoards().stream()
            .map(BoardResponseDto::from)
            .toList();
        return ResponseEntity.ok(ApiResponse.success(boards));
    }

    public ResponseEntity<ApiResponse<BoardResponseDto>> createBoard(String name) {
        BoardResponseDto board = BoardResponseDto.from(createBoardUseCase.createBoard(name));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(board));
    }

    public ResponseEntity<ApiResponse<BoardResponseDto>> renameBoard(UUID boardId, String name) {
        BoardResponseDto board = BoardResponseDto.from(manageBoardUseCase.rename(boardId, name));
        return ResponseEntity.ok(ApiResponse.success(board));
    }

    public ResponseEntity<Void> deleteBoard(UUID boardId) {
        manageBoardUseCase.delete(boardId);
        return ResponseEntity.noContent().build();
    }
}
