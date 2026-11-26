package com.louiekury.board.comment.application.updatecomment;

import com.louiekury.board.comment.application.model.CommentResult;
import com.louiekury.board.post.application.model.AuthorResult;

public interface UpdateCommentUseCase {

    CommentResult updateComment(String id, String content, AuthorResult author);
}
