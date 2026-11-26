package com.louiekury.board.comment.application.deletecomment;

import com.louiekury.board.post.application.model.AuthorResult;

public interface DeleteCommentUseCase {

    void deleteComment(String id, AuthorResult author);
}
