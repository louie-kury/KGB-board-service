package com.louiekury.board.comment.application;

import com.louiekury.board.comment.application.model.CommentNode;
import com.louiekury.board.comment.application.model.CommentPost;
import com.louiekury.board.comment.application.port.out.CommentStorePort;
import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;

public final class CommentOwnership {
    private CommentOwnership() {}

    public static CommentNode owned(CommentStorePort store, CommentPost post, String id, AuthorResult author) {
        CommentNode target = store.node(post.getId(), id, ErrorCode.NOT_FOUND);
        if (target.isDeleted()) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (!target.getOwner().equals(author.getMemberId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return target;
    }
}
