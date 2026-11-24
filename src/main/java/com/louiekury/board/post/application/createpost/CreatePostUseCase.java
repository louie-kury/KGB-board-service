package com.louiekury.board.post.application.createpost;

import com.louiekury.board.post.application.model.PostResult;

public interface CreatePostUseCase {

    PostResult createPost(CreatePostCommand command, String authorization);
}
