package com.louiekury.board.board.adapter.in.web.exception;

import com.louiekury.board.board.adapter.in.web.BoardController;
import com.louiekury.board.board.domain.exception.BoardInUseException;
import com.louiekury.board.board.domain.exception.BoardNameAlreadyExistsException;
import com.louiekury.board.board.domain.exception.BoardNotFoundException;
import com.louiekury.board.common.response.BaseResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = BoardController.class)
public class BoardExceptionHandler {

    @ExceptionHandler(BoardNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public BaseResponseEntity<Void> boardNotFound(BoardNotFoundException boardNotFoundException) {
        return new BaseResponseEntity<>(HttpStatus.NOT_FOUND.value(), boardNotFoundException.getMessage(), null);
    }

    @ExceptionHandler({BoardInUseException.class, BoardNameAlreadyExistsException.class})
    @ResponseStatus(HttpStatus.CONFLICT)
    public BaseResponseEntity<Void> boardConflict(RuntimeException runtimeException) {
        return new BaseResponseEntity<>(HttpStatus.CONFLICT.value(), runtimeException.getMessage(), null);
    }
}
