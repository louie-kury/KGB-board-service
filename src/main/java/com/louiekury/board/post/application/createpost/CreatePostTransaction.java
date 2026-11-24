package com.louiekury.board.post.application.createpost;

import com.louiekury.board.post.application.model.PostResult;
import com.louiekury.board.post.application.port.out.CreatePostPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreatePostTransaction {

    private final CreatePostPort posts;

    @Transactional
    public PostResult createPost(CreatePostCommand command) {
        return posts.getPreviousPostForUpdate(command).orElseGet(() -> posts.createPost(command));
    }
}
