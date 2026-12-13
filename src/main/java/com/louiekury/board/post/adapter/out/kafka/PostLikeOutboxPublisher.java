package com.louiekury.board.post.adapter.out.kafka;

import com.louiekury.board.post.adapter.out.mysql.entity.PostLikeOutboxEntity;
import com.louiekury.board.post.adapter.out.mysql.repository.PostLikeOutboxRepository;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class PostLikeOutboxPublisher {
    private final PostLikeOutboxRepository postLikeOutboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final TransactionTemplate transactionTemplate;
    private final String topic;

    public PostLikeOutboxPublisher(PostLikeOutboxRepository postLikeOutboxRepository,
                                   KafkaTemplate<String, String> kafkaTemplate,
                                   PlatformTransactionManager platformTransactionManager,
                                   @Value("${board.post-like-confirmed-topic}") String topic) {
        this.postLikeOutboxRepository = postLikeOutboxRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
        transactionTemplate = new TransactionTemplate(platformTransactionManager);
        transactionTemplate.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Scheduled(cron = "${board.post-like-confirmed-cron:* * * * * *}", zone = "UTC")
    public void publishPending() {
        for (int index = 0; index < 100; index++) {
            Boolean sent = transactionTemplate.execute((TransactionStatus transactionStatus) -> publishNext());
            if (!Boolean.TRUE.equals(sent)) {
                return;
            }
        }
    }

    private boolean publishNext() {
        PostLikeOutboxEntity postLikeOutboxEntity = postLikeOutboxRepository
                .findFirstByEventTypeAndPublishedAtIsNullOrderByIdAsc(PostLikeOutboxEntity.TYPE).orElse(null);
        if (postLikeOutboxEntity == null) {
            return false;
        }
        try {
            kafkaTemplate.send(topic, postLikeOutboxEntity.getAggregateUuid(), postLikeOutboxEntity.getPayload())
                    .get(5, TimeUnit.SECONDS);
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("좋아요 확정 이벤트 발행 중단", interruptedException);
        } catch (ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("좋아요 확정 이벤트 발행 실패", exception);
        }
        postLikeOutboxEntity.markPublished();
        return true;
    }
}
