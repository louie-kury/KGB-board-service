package com.louiekury.board.post.application.service.command;

import com.louiekury.board.post.application.port.in.command.DeletePostUseCase;
import com.louiekury.board.post.application.port.out.PostRepositoryPort;
import org.springframework.stereotype.Service;

@Service
public class DeletePostService implements DeletePostUseCase {

    private final PostRepositoryPort postRepositoryPort;

    public DeletePostService(PostRepositoryPort postRepositoryPort) {
        this.postRepositoryPort = postRepositoryPort;
    }

    @Override
    public void deletePost(String postUuid, String authorUuid) {
        postRepositoryPort.delete(postUuid, authorUuid);
    }
}
