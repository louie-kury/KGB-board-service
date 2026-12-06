package com.louiekury.board.post.application.service.command;

import com.louiekury.board.post.application.port.in.command.CreatePostUseCase;
import com.louiekury.board.post.application.port.in.dto.CreatePostRequestDto;
import com.louiekury.board.post.application.port.in.dto.PostDetailResultDto;
import com.louiekury.board.post.application.port.out.PostRepositoryPort;
import com.louiekury.board.post.domain.model.PostDomain;
import org.springframework.stereotype.Service;

@Service
public class CreatePostService implements CreatePostUseCase {

    private final PostRepositoryPort postRepository;

    public CreatePostService(PostRepositoryPort postRepository) {
        this.postRepository = postRepository;
    }

    @Override
    public PostDetailResultDto createPost(CreatePostRequestDto request, String authorUuid) {
        PostDomain post = PostDomain.create(request.getBoardUuid(), request.getCategoryUuid(),
                authorUuid, request.getTitle(), request.getContent());
        return postRepository.save(post);
    }
}
