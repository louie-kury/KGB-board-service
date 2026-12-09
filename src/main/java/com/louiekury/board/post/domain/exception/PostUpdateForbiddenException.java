package com.louiekury.board.post.domain.exception;

public class PostUpdateForbiddenException extends RuntimeException {

    public PostUpdateForbiddenException() {
        super("게시글 작성자만 수정할 수 있습니다.");
    }
}
