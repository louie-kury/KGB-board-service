package com.louiekury.board.post.application.port.out;

import com.louiekury.board.post.application.model.PostDetailResult;
import com.louiekury.board.post.application.getposts.PostPageResult;
import com.louiekury.board.post.application.model.AuthorResult;

public interface ManagePostPort {

    PostPageResult getPosts(String board, String category, int page, int size, AuthorResult viewer);

    PostDetailResult getPost(String id, AuthorResult viewer);

    long countView(String id);

    String getOwner(String id);

    String getOwnerForUpdate(String id);

    void updatePost(String id, String title, String content);

    void deletePost(String id);
}
