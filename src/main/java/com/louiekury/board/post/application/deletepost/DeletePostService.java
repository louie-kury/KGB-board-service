package com.louiekury.board.post.application.deletepost;

import com.louiekury.board.post.application.PostOwnership;
import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.post.application.port.out.ManagePostPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeletePostService implements DeletePostUseCase {
    private final ManagePostPort posts;

    @Override
    @Transactional
    public void deletePost(String id, AuthorResult author) {
        PostOwnership.checkOwner(posts, id, author);
        posts.deletePost(id);
    }
}
