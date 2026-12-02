package com.louiekury.board.post.domain.exception;

public class PostTargetNotFoundException extends RuntimeException {

    public PostTargetNotFoundException() {
        super("게시판 또는 카테고리를 찾을 수 없습니다.");
    }
}
