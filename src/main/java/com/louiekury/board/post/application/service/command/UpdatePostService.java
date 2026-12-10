package com.louiekury.board.post.application.service.command;

import com.louiekury.board.post.application.port.in.command.UpdatePostUseCase;
import com.louiekury.board.post.application.port.in.dto.PostResponseDto;
import com.louiekury.board.post.application.port.in.dto.UpdatePostRequestDto;
import com.louiekury.board.post.application.port.out.PostRepositoryPort;
import com.louiekury.board.post.domain.model.PostDomain;
import org.springframework.stereotype.Service;

@Service
public class UpdatePostService implements UpdatePostUseCase {

    private final PostRepositoryPort postRepositoryPort;

    public UpdatePostService(PostRepositoryPort postRepositoryPort) {
        this.postRepositoryPort = postRepositoryPort;
    }

    @Override
    public PostResponseDto updatePost(String postUuid, UpdatePostRequestDto updatePostRequestDto, String authorUuid) {
        PostDomain.validateUpdate(updatePostRequestDto.getTitle(), updatePostRequestDto.getContent());
        return postRepositoryPort.update(postUuid, authorUuid, updatePostRequestDto);
    }
}
