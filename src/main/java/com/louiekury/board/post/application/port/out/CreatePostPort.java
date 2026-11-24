package com.louiekury.board.post.application.port.out;

import com.louiekury.board.post.application.createpost.CreatePostCommand;
import com.louiekury.board.post.application.model.PostResult;
import java.util.Optional;

public interface CreatePostPort {

    Optional<PostResult> getPreviousPost(CreatePostCommand command);

    Optional<PostResult> getPreviousPostForUpdate(CreatePostCommand command);

    PostResult createPost(CreatePostCommand command);
}
