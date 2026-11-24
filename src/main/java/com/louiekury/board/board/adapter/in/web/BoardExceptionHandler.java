package com.louiekury.board.board.adapter.in.web;

import com.louiekury.board.board.application.createboard.BoardConflictException;
import com.louiekury.board.board.application.manageboard.BoardInUseException;
import com.louiekury.board.board.application.manageboard.BoardNotFoundException;
import com.louiekury.board.global.web.response.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
@RestControllerAdvice(assignableTypes = BoardController.class)
public class BoardExceptionHandler {

    @ExceptionHandler(BoardConflictException.class)
    public ResponseEntity<ApiResponse<Void>> handleConflict(BoardConflictException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(ApiResponse.error("BOARD_CONFLICT", exception.getMessage()));
    }

    @ExceptionHandler(BoardNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissing(BoardNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(ApiResponse.error("BOARD_NOT_FOUND", exception.getMessage()));
    }

    @ExceptionHandler(BoardInUseException.class)
    public ResponseEntity<ApiResponse<Void>> handleInUse(BoardInUseException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(ApiResponse.error("BOARD_IN_USE", exception.getMessage()));
    }
}
