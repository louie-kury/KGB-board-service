package com.louiekury.board.board.domain.exception;

public class BoardNameAlreadyExistsException extends RuntimeException {

    public BoardNameAlreadyExistsException() {
        this(null);
    }

    public BoardNameAlreadyExistsException(Throwable cause) {
        super("이미 사용 중인 게시판 이름입니다.", cause);
    }
}
