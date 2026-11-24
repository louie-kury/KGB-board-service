package com.louiekury.board.board.application.manageboard;

public class BoardNotFoundException extends RuntimeException {
    public BoardNotFoundException() {
        super("게시판을 찾을 수 없습니다.");
    }
}
