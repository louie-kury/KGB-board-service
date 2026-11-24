package com.louiekury.board.board.application.manageboard;

public class BoardInUseException extends RuntimeException {
    public BoardInUseException(Throwable cause) {
        super("게시글이 있는 게시판은 삭제할 수 없습니다.", cause);
    }
}
