package com.louiekury.board.board.application.createboard;

public class BoardConflictException extends RuntimeException {
    public BoardConflictException(Throwable cause) {
        super("이미 존재하는 게시판입니다.", cause);
    }
}
