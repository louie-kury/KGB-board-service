package com.louiekury.board.comment.application.createcomment;

import com.louiekury.board.comment.application.model.CommentResult;
import com.louiekury.board.post.application.model.AuthorResult;

public interface CreateCommentUseCase {

    CommentResult createComment(String postId, String parentId, String content, String key, AuthorResult author);
}
