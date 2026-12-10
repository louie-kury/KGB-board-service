package com.louiekury.board.post.domain.exception;

public class PostImageLinkException extends RuntimeException {

    public PostImageLinkException() {
        super("이미지를 글에 연결하지 못했습니다.");
    }
}
