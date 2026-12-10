package com.louiekury.board.post.domain.exception;

public class PostLikeUnavailableException extends RuntimeException {
    public PostLikeUnavailableException(Throwable cause) {
        super("좋아요 요청의 Kafka 접수를 확인하지 못했습니다.", cause);
    }
}
