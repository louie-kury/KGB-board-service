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
import org.springframework.transaction.annotation.Transactional;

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
    @Transactional(noRollbackFor = PostImageLinkException.class)
    public PostResponseDto updatePost(String postUuid, UpdatePostRequestDto updatePostRequestDto, String authorUuid) {
        List<UUID> mediaIds = updatePostRequestDto.getMediaIds();
        PostDomain.validateUpdate(updatePostRequestDto.getTitle(), updatePostRequestDto.getContent(), mediaIds != null);
        if (mediaIds != null && new HashSet<>(mediaIds).size() != mediaIds.size()) {
            throw new IllegalArgumentException("사진 ID가 중복되었습니다.");
        }
        if (mediaIds != null && !replacementEnabled) {
            if (mediaIds.isEmpty() || mediaIds.size() > 5) {
                throw new PostImageLinkException("사진 추가만 지원합니다.", null);
            }
            UUID postId = UUID.fromString(postUuid);
            UUID uploaderId = UUID.fromString(authorUuid);
            postRepositoryPort.lockForImageAttachment(postUuid, authorUuid);
            List<UUID> linked = List.copyOf(postImageLinkPort.findLinkedMediaIds(postId));
            // Only a matching prefix can be extended safely with single-image POSTs.
            if (linked.size() > mediaIds.size() || !mediaIds.subList(0, linked.size()).equals(linked)) {
                throw new PostImageLinkException("기존 사진이 변경되었거나 교체를 지원하지 않습니다.", null);
            }
            for (UUID mediaId : mediaIds.subList(linked.size(), mediaIds.size())) {
                postImageLinkPort.link(postId, mediaId, uploaderId);
            }
            return postRepositoryPort.update(postUuid, authorUuid, updatePostRequestDto);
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
