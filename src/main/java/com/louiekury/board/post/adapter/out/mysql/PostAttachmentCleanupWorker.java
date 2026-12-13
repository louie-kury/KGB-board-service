package com.louiekury.board.post.adapter.out.mysql;

import com.louiekury.board.post.adapter.out.mysql.entity.PostAttachmentCleanupEntity;
import com.louiekury.board.post.adapter.out.mysql.repository.PostAttachmentCleanupRepository;
import com.louiekury.board.post.application.port.out.PostImageLinkPort;
import com.louiekury.board.post.domain.exception.PostImageLinkException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Component
@ConditionalOnProperty(name = "media.replacement-enabled", havingValue = "true")
@RequiredArgsConstructor
public class PostAttachmentCleanupWorker {
    private final PostAttachmentCleanupRepository postAttachmentCleanupRepository;
    private final PostImageLinkPort postImageLinkPort;
    private final TransactionTemplate transactionTemplate;

    @Scheduled(fixedDelayString = "${media.cleanup-delay-ms:5000}", initialDelayString = "${media.cleanup-delay-ms:5000}")
    public void processPending() {
        for (int count = 0; count < 50; count++) {
            if (!Boolean.TRUE.equals(transactionTemplate.execute(
                    (TransactionStatus transactionStatus) -> processNext()))) {
                return;
            }
        }
    }

    private boolean processNext() {
        PostAttachmentCleanupEntity postAttachmentCleanupEntity = postAttachmentCleanupRepository
                .findFirstByNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(Instant.now()).orElse(null);
        if (postAttachmentCleanupEntity == null) {
            return false;
        }
        try {
            postImageLinkPort.replace(UUID.fromString(postAttachmentCleanupEntity.getPostUuid()), List.of(),
                    UUID.fromString(postAttachmentCleanupEntity.getAuthorUuid()));
            postAttachmentCleanupRepository.delete(postAttachmentCleanupEntity);
        } catch (PostImageLinkException postImageLinkException) {
            postAttachmentCleanupEntity.retryLater();
            log.warn("게시글 {} 첨부 해제 재시도 예정", postAttachmentCleanupEntity.getPostUuid(), postImageLinkException);
        }
        return true;
    }
}
