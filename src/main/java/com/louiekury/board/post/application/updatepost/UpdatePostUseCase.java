package com.louiekury.board.post.application.updatepost;

import com.louiekury.board.post.application.model.PostDetailResult;
import com.louiekury.board.post.application.model.AuthorResult;

public interface UpdatePostUseCase {

    PostDetailResult updatePost(String id, AuthorResult author, String authorization, UpdatePostCommand command);
}
