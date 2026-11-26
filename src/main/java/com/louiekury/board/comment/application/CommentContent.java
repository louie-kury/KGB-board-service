package com.louiekury.board.comment.application;

import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;

public final class CommentContent {
    private CommentContent() {}

    public static void validateContent(String content) {
        if (content == null || content.isBlank() || content.codePointCount(0, content.length()) > 2000)
            throw new BusinessException(ErrorCode.VALIDATION_ERROR);
    }
}
