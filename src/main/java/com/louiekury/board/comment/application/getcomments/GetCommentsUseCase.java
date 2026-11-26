package com.louiekury.board.comment.application.getcomments;

import com.louiekury.board.comment.application.model.CommentPageResult;
import com.louiekury.board.post.application.model.AuthorResult;

public interface GetCommentsUseCase {

    CommentPageResult getComments(String postId, String parentId, int page, int size, AuthorResult viewer);
}
