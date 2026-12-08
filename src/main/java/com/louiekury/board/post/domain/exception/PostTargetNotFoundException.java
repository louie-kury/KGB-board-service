package com.louiekury.board.post.domain.exception;

public class PostTargetNotFoundException extends RuntimeException {

    public PostTargetNotFoundException() {
        this("게시판을 찾을 수 없습니다.");
    }

    public PostTargetNotFoundException(String message) {
        super(message);
    }
}
