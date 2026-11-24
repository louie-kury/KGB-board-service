package com.louiekury.board.board.adapter.in.web;

import com.louiekury.board.board.adapter.in.web.dto.request.BoardNameRequest;
import com.louiekury.board.board.adapter.in.web.dto.response.BoardResponseDto;
import com.louiekury.board.global.web.response.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
@RestController
@RequestMapping("/api/boards")
@RequiredArgsConstructor
public class BoardController {

    private final BoardWebAdapter boardWebAdapter;

    @GetMapping
    public ResponseEntity<ApiResponse<List<BoardResponseDto>>> getBoards() {
        return boardWebAdapter.getBoards();
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BoardResponseDto>> createBoard(@Valid @RequestBody BoardNameRequest request) {
        return boardWebAdapter.createBoard(request.name());
    }

    @PatchMapping("/{boardId}")
    public ResponseEntity<ApiResponse<BoardResponseDto>> renameBoard(
        @PathVariable("boardId") UUID boardId, @Valid @RequestBody BoardNameRequest request) {
        return boardWebAdapter.renameBoard(boardId, request.name());
    }

    @DeleteMapping("/{boardId}")
    public ResponseEntity<Void> deleteBoard(@PathVariable("boardId") UUID boardId) {
        return boardWebAdapter.deleteBoard(boardId);
    }
}
