package com.louiekury.board.post.application.getposts;

import com.louiekury.board.post.application.model.AuthorResult;

public interface GetPostsUseCase {

    PostPageResult getPosts(String board, String category, int page, int size, AuthorResult viewer);
}
