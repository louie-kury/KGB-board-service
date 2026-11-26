package com.louiekury.board.post.application;

import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.post.application.port.out.ManagePostPort;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;

public final class PostOwnership {
    private PostOwnership() {}

    public static void checkOwner(ManagePostPort posts, String id, AuthorResult author) {
        if (!posts.getOwnerForUpdate(id).equals(author.getMemberId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }
}
