package com.louiekury.board.post.application.service.command;

import com.louiekury.board.post.application.port.in.command.DeletePostUseCase;
import com.louiekury.board.post.application.port.out.PostRepositoryPort;
import org.springframework.stereotype.Service;

@Service
public class DeletePostService implements DeletePostUseCase {

    private final PostRepositoryPort postRepository;

    public DeletePostService(PostRepositoryPort postRepository) {
        this.postRepository = postRepository;
    }

    @Override
    public void deletePost(String postUuid, String authorUuid) {
        postRepository.delete(postUuid, authorUuid);
    }
}
