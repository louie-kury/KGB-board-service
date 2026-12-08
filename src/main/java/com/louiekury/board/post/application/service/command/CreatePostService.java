package com.louiekury.board.post.application.service.command;

import com.louiekury.board.post.application.port.in.command.CreatePostUseCase;
import com.louiekury.board.post.application.port.in.dto.CreatePostRequestDto;
import com.louiekury.board.post.application.port.in.dto.CreatePostResponseDto;
import com.louiekury.board.post.application.port.out.PostRepositoryPort;
import com.louiekury.board.post.domain.model.PostDomain;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class CreatePostService implements CreatePostUseCase {
    private final PostRepositoryPort postRepositoryPort;

    public CreatePostService(PostRepositoryPort postRepositoryPort) {
        this.postRepositoryPort = postRepositoryPort;
    }

    @Override
    public CreatePostResponseDto createPost(CreatePostRequestDto createPostRequestDto) {
        PostDomain postDomain = PostDomain.create(createPostRequestDto.getBoardUuid().toString(),
                Objects.toString(createPostRequestDto.getCategoryUuid(), null), createPostRequestDto.getAccountUuid().toString(),
                createPostRequestDto.getTitle(), createPostRequestDto.getContent());
        return new CreatePostResponseDto(postRepositoryPort.save(postDomain));
    }
}
