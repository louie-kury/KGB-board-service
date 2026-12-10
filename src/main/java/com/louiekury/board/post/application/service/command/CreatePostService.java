package com.louiekury.board.post.application.service.command;

import com.louiekury.board.post.application.port.in.command.CreatePostUseCase;
import com.louiekury.board.post.application.port.in.dto.CreatePostRequestDto;
import com.louiekury.board.post.application.port.in.dto.CreatePostResponseDto;
import com.louiekury.board.post.application.port.in.dto.PostResponseDto;
import com.louiekury.board.post.application.port.out.PostImageLinkPort;
import com.louiekury.board.post.application.port.out.PostRepositoryPort;
import com.louiekury.board.post.domain.exception.PostImageLinkException;
import com.louiekury.board.post.domain.model.PostDomain;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class CreatePostService implements CreatePostUseCase {
    private final PostRepositoryPort postRepositoryPort;
    private final PostImageLinkPort postImageLinkPort;

    public CreatePostService(PostRepositoryPort postRepositoryPort, PostImageLinkPort postImageLinkPort) {
        this.postRepositoryPort = postRepositoryPort;
        this.postImageLinkPort = postImageLinkPort;
    }

    @Override
    public CreatePostResponseDto createPost(CreatePostRequestDto createPostRequestDto) {
        List<UUID> mediaIds = distinctMediaIds(createPostRequestDto.getMediaIds());
        PostDomain postDomain = PostDomain.create(createPostRequestDto.getBoardUuid().toString(),
                Objects.toString(createPostRequestDto.getCategoryUuid(), null), createPostRequestDto.getAccountUuid().toString(),
                createPostRequestDto.getTitle(), createPostRequestDto.getContent());
        PostResponseDto saved = postRepositoryPort.save(postDomain);
        try {
            for (UUID mediaId : mediaIds) {
                postImageLinkPort.link(UUID.fromString(saved.getPostUuid()), mediaId, createPostRequestDto.getAccountUuid());
            }
        } catch (RuntimeException failed) {
            postRepositoryPort.delete(saved.getPostUuid(), saved.getAuthorUuid());
            if (failed instanceof PostImageLinkException linkFailed) {
                throw linkFailed;
            }
            throw new PostImageLinkException();
        }
        return new CreatePostResponseDto(saved);
    }

    private static List<UUID> distinctMediaIds(List<UUID> mediaIds) {
        if (mediaIds == null || mediaIds.isEmpty()) {
            return List.of();
        }
        Set<UUID> distinct = new LinkedHashSet<>(mediaIds);
        if (distinct.size() > 5) {
            throw new IllegalArgumentException("이미지는 5개까지 등록할 수 있습니다.");
        }
        return List.copyOf(distinct);
    }
}
