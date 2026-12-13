package com.louiekury.board.post.application.service.command;

import com.louiekury.board.post.application.port.in.command.AttachPostImageUseCase;
import com.louiekury.board.post.application.port.in.dto.AttachPostImageRequestDto;
import com.louiekury.board.post.application.port.out.PostImageLinkPort;
import com.louiekury.board.post.application.port.out.PostRepositoryPort;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttachPostImageService implements AttachPostImageUseCase {

    private final PostRepositoryPort postRepositoryPort;
    private final PostImageLinkPort postImageLinkPort;

    public AttachPostImageService(PostRepositoryPort postRepositoryPort, PostImageLinkPort postImageLinkPort) {
        this.postRepositoryPort = postRepositoryPort;
        this.postImageLinkPort = postImageLinkPort;
    }

    @Override
    @Transactional
    public void attach(AttachPostImageRequestDto attachPostImageRequestDto) {
        UUID postUuid = attachPostImageRequestDto.getPostUuid();
        UUID accountUuid = attachPostImageRequestDto.getAccountUuid();
        UUID mediaId = attachPostImageRequestDto.getMediaId();
        postRepositoryPort.lockForImageAttachment(postUuid.toString(), accountUuid.toString());
        Set<UUID> mediaIdSet = postImageLinkPort.findLinkedMediaIds(postUuid);
        if (mediaIdSet.contains(mediaId)) {
            return;
        }
        if (mediaIdSet.size() >= 5) {
            throw new IllegalArgumentException("이미지는 5개까지 등록할 수 있습니다.");
        }
        postImageLinkPort.link(postUuid, mediaId, accountUuid);
    }
}
