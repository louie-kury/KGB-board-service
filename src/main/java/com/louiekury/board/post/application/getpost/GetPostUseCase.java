package com.louiekury.board.post.application.getpost;

import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.post.application.model.PostDetailResult;

public interface GetPostUseCase {

    PostDetailResult getPost(String id, AuthorResult viewer);

    PostDetailResult peekPost(String id, AuthorResult viewer);
}
