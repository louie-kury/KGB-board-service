package com.louiekury.board.post.application.service.command;

import com.louiekury.board.post.application.port.in.command.UpdatePostUseCase;
import com.louiekury.board.post.application.port.in.dto.PostDetailResultDto;
import com.louiekury.board.post.application.port.in.dto.UpdatePostRequestDto;
import com.louiekury.board.post.application.port.out.PostRepositoryPort;
import com.louiekury.board.post.domain.model.PostDomain;
import org.springframework.stereotype.Service;

@Service
public class UpdatePostService implements UpdatePostUseCase {

    private final PostRepositoryPort postRepository;

    public UpdatePostService(PostRepositoryPort postRepository) {
        this.postRepository = postRepository;
    }

    @Override
    public PostDetailResultDto updatePost(String postUuid, UpdatePostRequestDto request, String authorUuid) {
        PostDomain.validateUpdate(request.getTitle(), request.getContent());
        return postRepository.update(postUuid, authorUuid, request);
    }
}
