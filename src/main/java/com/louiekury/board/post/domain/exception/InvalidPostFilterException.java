package com.louiekury.board.post.domain.exception;

public class InvalidPostFilterException extends IllegalArgumentException {

    public InvalidPostFilterException(String message) {
        super(message);
    }
}
