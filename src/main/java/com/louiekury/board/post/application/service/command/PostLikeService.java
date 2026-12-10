package com.louiekury.board.post.application.service.command;

import com.louiekury.board.post.application.port.in.command.ApplyPostLikeBatchUseCase;
import com.louiekury.board.post.application.port.in.command.RequestPostLikeUseCase;
import com.louiekury.board.post.application.port.in.dto.PostLikeRequestDto;
import com.louiekury.board.post.application.port.out.PostLikePublisherPort;
import com.louiekury.board.post.application.port.out.PostLikeRepositoryPort;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class PostLikeService implements RequestPostLikeUseCase, ApplyPostLikeBatchUseCase {

    private static final int IMMEDIATE_LIMIT = 100;
    private final PostLikeRepositoryPort postLikeRepositoryPort;
    private final PostLikePublisherPort postLikePublisherPort;
    private final TransactionTemplate transactionTemplate;

    public PostLikeService(PostLikeRepositoryPort postLikeRepositoryPort, PostLikePublisherPort postLikePublisherPort,
                           PlatformTransactionManager platformTransactionManager) {
        this.postLikeRepositoryPort = postLikeRepositoryPort;
        this.postLikePublisherPort = postLikePublisherPort;
        this.transactionTemplate = new TransactionTemplate(platformTransactionManager);
        this.transactionTemplate.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    @Override
    public void request(PostLikeRequestDto postLikeRequestDto) {
        try {
            transactionTemplate.executeWithoutResult((TransactionStatus transactionStatus) -> {
                if (postLikeRepositoryPort.reserveForKafkaOrApply(postLikeRequestDto, IMMEDIATE_LIMIT)) {
                    postLikePublisherPort.publish(postLikeRequestDto);
                }
            });
        } catch (DataIntegrityViolationException dataIntegrityViolationException) {
            // 인기 글의 공유 잠금에서는 같은 키의 두 요청이 동시에 접수될 수 있다.
            if (!postLikeRepositoryPort.hasRequest(postLikeRequestDto)) {
                throw dataIntegrityViolationException;
            }
        }
    }

    @Override
    public void applyBatch(List<PostLikeRequestDto> postLikeRequestDtoList) {
        postLikeRepositoryPort.applyBatch(postLikeRequestDtoList);
    }
}
