package com.louiekury.board.category.domain.exception;

public class CategoryNameAlreadyExistsException extends RuntimeException {

    public CategoryNameAlreadyExistsException(Throwable cause) {
        super("이미 사용 중인 카테고리 이름입니다.", cause);
    }
}
