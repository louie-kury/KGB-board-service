package com.louiekury.board.post.domain.exception;

public class PostIdempotencyConflictException extends RuntimeException {
    public PostIdempotencyConflictException() {
        super("같은 등록 키에 다른 요청값이 전달되었습니다.");
    }
}
