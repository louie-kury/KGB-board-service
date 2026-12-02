package com.louiekury.board.board.domain.exception;

public class BoardInUseException extends RuntimeException {

    public BoardInUseException(Throwable cause) {
        super("참조 중인 게시판은 삭제할 수 없습니다.", cause);
    }
}
