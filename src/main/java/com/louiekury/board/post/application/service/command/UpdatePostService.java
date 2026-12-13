package com.louiekury.board.post.application.service.command;

import org.springframework.beans.factory.annotation.Value;
import com.louiekury.board.post.application.port.in.command.UpdatePostUseCase;
import com.louiekury.board.post.application.port.in.dto.PostResponseDto;
import com.louiekury.board.post.application.port.in.dto.UpdatePostRequestDto;
import com.louiekury.board.post.application.port.out.PostRepositoryPort;
import com.louiekury.board.post.domain.model.PostDomain;
import com.louiekury.board.post.application.port.out.PostImageLinkPort;
import com.louiekury.board.post.domain.exception.PostImageLinkException;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class UpdatePostService implements UpdatePostUseCase {

    private final boolean replacementEnabled;
    private final PostRepositoryPort postRepositoryPort;

    private final PostImageLinkPort postImageLinkPort;

    public UpdatePostService(PostRepositoryPort postRepositoryPort, PostImageLinkPort postImageLinkPort,
                                 @Value("${media.replacement-enabled:false}") boolean replacementEnabled) {
        this.replacementEnabled = replacementEnabled;
        this.postImageLinkPort = postImageLinkPort;
        this.postRepositoryPort = postRepositoryPort;
    }

    @Override
    public PostResponseDto updatePost(String postUuid, UpdatePostRequestDto updatePostRequestDto, String authorUuid) {
        List<UUID> mediaIds = updatePostRequestDto.getMediaIds();
        PostDomain.validateUpdate(updatePostRequestDto.getTitle(), updatePostRequestDto.getContent(), mediaIds != null);
        if (mediaIds != null && new HashSet<>(mediaIds).size() != mediaIds.size()) {
            throw new IllegalArgumentException("사진 ID가 중복되었습니다.");
        }
        if (mediaIds != null && !replacementEnabled) {
            throw new PostImageLinkException("미디어 서비스에서 사진 교체를 아직 지원하지 않습니다.", null);
        }
        PostResponseDto postResponseDto = postRepositoryPort.update(postUuid, authorUuid, updatePostRequestDto);
        if (mediaIds != null) {
            try {
                postImageLinkPort.replace(UUID.fromString(postUuid), mediaIds, UUID.fromString(authorUuid));
            } catch (PostImageLinkException postImageLinkException) {
                throw new PostImageLinkException("게시글은 저장됐지만 사진 변경 결과를 확인하지 못했습니다.", postImageLinkException);
            }
        }
        return postResponseDto;
    }
}
