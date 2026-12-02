package com.louiekury.board.board.domain.exception;

public class BoardNotFoundException extends RuntimeException {

    public BoardNotFoundException() {
        super("게시판을 찾을 수 없습니다.");
    }
}
