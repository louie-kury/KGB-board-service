package com.louiekury.board.post;

import com.louiekury.board.board.adapter.out.mysql.entity.BoardEntity;
import com.louiekury.board.post.adapter.out.kafka.PostLikeOutboxPublisher;
import com.louiekury.board.post.adapter.out.mysql.entity.PostLikeOutboxEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.PostEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.PostLikeEntity;
import com.louiekury.board.post.application.port.in.command.ApplyPostLikeBatchUseCase;
import com.louiekury.board.post.application.port.in.command.RequestPostLikeUseCase;
import com.louiekury.board.post.application.port.in.dto.PostLikeRequestDto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"eureka.client.enabled=false",
        "spring.datasource.url=${board.test.datasource.url:jdbc:h2:mem:post_like;MODE=MySQL}",
        "spring.datasource.username=${board.test.datasource.username:sa}",
        "spring.datasource.password=${board.test.datasource.password:}"})
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1, topics = {PostLikeIntegrationTest.TOPIC, PostLikeIntegrationTest.CONFIRMED,
        PostLikeIntegrationTest.CONFIRMED + ".dlt"})
@DirtiesContext
class PostLikeIntegrationTest {

    static final String TOPIC = "community.post.like.v1";
    static final String CONFIRMED = "board.post-like.v1";
    private static final String PATH = "/api/posts/{postUuid}/like";
    private final UUID actorUuid = UUID.randomUUID();

    @Autowired private MockMvc mockMvc;
    @Autowired private PostLikeOutboxPublisher postLikeOutboxPublisher;
    @Autowired private EmbeddedKafkaBroker embeddedKafkaBroker;
    @Autowired private JsonMapper jsonMapper;
    @Autowired private EntityManager entityManager;
    @Autowired private TransactionTemplate transactionTemplate;
    @Autowired private KafkaListenerEndpointRegistry kafkaListenerEndpointRegistry;
    @Autowired private ApplyPostLikeBatchUseCase applyPostLikeBatchUseCase;
    @Autowired private RequestPostLikeUseCase requestPostLikeUseCase;
    @MockitoSpyBean(name = "kafkaTemplate") private KafkaTemplate<?, ?> kafkaTemplate;

    @Test
    void appliesAt99And100ImmediatelyAndAggregatesAbove100ThroughKafka() throws Exception {
        UUID postUuid = createPost(99, UUID.randomUUID());
        UUID secondActorUuid = UUID.randomUUID();
        UUID thirdActorUuid = UUID.randomUUID();
        UUID likeKey = UUID.randomUUID();
        accept(put(PATH, postUuid), actorUuid, likeKey, true);
        assertPost(postUuid, actorUuid, 100, true);
        accept(put(PATH, postUuid), actorUuid, UUID.randomUUID(), true);
        accept(put(PATH, postUuid), secondActorUuid, UUID.randomUUID(), true);
        assertPost(postUuid, secondActorUuid, 101, true);
        verify(kafkaTemplate, never()).send(eq(TOPIC), any(), any());

        UUID queuedKey = UUID.randomUUID();
        accept(put(PATH, postUuid), thirdActorUuid, queuedKey, true);
        accept(put(PATH, postUuid), thirdActorUuid, queuedKey, true);
        assertPost(postUuid, thirdActorUuid, 101, false);
        assertThat(events(postUuid)).hasSize(2);

        MessageListenerContainer messageListenerContainer = kafkaListenerEndpointRegistry.getListenerContainer("board-post-like");
        messageListenerContainer.start();
        try {
            await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertPost(postUuid, thirdActorUuid, 102, true));
            accept(delete(PATH, postUuid), thirdActorUuid, UUID.randomUUID(), false);
            await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertPost(postUuid, thirdActorUuid, 101, false));
            accept(put(PATH, postUuid), thirdActorUuid, queuedKey, true);
            assertPost(postUuid, thirdActorUuid, 101, false);
            List<PostLikeOutboxEntity> postLikeOutboxEntityList = events(postUuid);
            assertThat(postLikeOutboxEntityList).hasSize(3);
            assertConfirmation(postLikeOutboxEntityList.get(1), postUuid, secondActorUuid);
            assertConfirmation(postLikeOutboxEntityList.get(2), postUuid, thirdActorUuid);
            assertPublished(postUuid, postLikeOutboxEntityList);
        } finally {
            messageListenerContainer.stop();
        }
    }

    @Test
    void delayedKafkaRecordsAndRetriesCannotReverseANewerImmediateCancellation() throws Exception {
        UUID postUuid = createPost(101, actorUuid);
        UUID queuedActorUuid = UUID.randomUUID();
        PostLikeRequestDto unlikePostLikeRequestDto = new PostLikeRequestDto(postUuid, actorUuid, UUID.randomUUID(), false);
        PostLikeRequestDto likePostLikeRequestDto = new PostLikeRequestDto(postUuid, queuedActorUuid, UUID.randomUUID(), true);
        accept(delete(PATH, postUuid), actorUuid, unlikePostLikeRequestDto.getRequestUuid(), false);
        accept(put(PATH, postUuid), queuedActorUuid, likePostLikeRequestDto.getRequestUuid(), true);

        applyPostLikeBatchUseCase.applyBatch(List.of(unlikePostLikeRequestDto));
        assertPost(postUuid, actorUuid, 100, false);
        accept(delete(PATH, postUuid), queuedActorUuid, UUID.randomUUID(), false);
        applyPostLikeBatchUseCase.applyBatch(List.of(unlikePostLikeRequestDto, likePostLikeRequestDto, likePostLikeRequestDto));
        accept(put(PATH, postUuid), queuedActorUuid, likePostLikeRequestDto.getRequestUuid(), true);
        assertPost(postUuid, queuedActorUuid, 100, false);
    }

    @Test
    void unacknowledgedPublicationCanBeRetriedWithTheSameKey() throws Exception {
        UUID postUuid = createPost(101, actorUuid);
        UUID retryKey = UUID.randomUUID();
        doReturn(CompletableFuture.failedFuture(new TimeoutException("no acknowledgement")))
                .doCallRealMethod().when(kafkaTemplate).send(eq(TOPIC), any(), any());
        mockMvc.perform(delete(PATH, postUuid).header("X-Account-Id", actorUuid).header("Idempotency-Key", retryKey))
                .andExpect(status().isServiceUnavailable());
        PostLikeRequestDto postLikeRequestDto = new PostLikeRequestDto(postUuid, actorUuid, retryKey, false);
        applyPostLikeBatchUseCase.applyBatch(List.of(postLikeRequestDto));
        assertPost(postUuid, actorUuid, 101, true);
        accept(delete(PATH, postUuid), actorUuid, retryKey, false);
        applyPostLikeBatchUseCase.applyBatch(List.of(postLikeRequestDto));
        assertPost(postUuid, actorUuid, 100, false);
    }

    @Test
    void rejectsAnonymousRequestsInvalidKeysAndMissingPosts() throws Exception {
        UUID postUuid = UUID.randomUUID();
        mockMvc.perform(put(PATH, postUuid).header("Idempotency-Key", UUID.randomUUID())).andExpect(status().isUnauthorized());
        mockMvc.perform(put(PATH, postUuid).header("X-Account-Id", actorUuid)).andExpect(status().isBadRequest());
        mockMvc.perform(put(PATH, postUuid).header("X-Account-Id", actorUuid).header("Idempotency-Key", "1-1-1-1-1"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put(PATH, postUuid).header("X-Account-Id", actorUuid).header("Idempotency-Key", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void listShowsPersistedLikesAndCountsOnlyActiveCommentsForThePost() throws Exception {
        UUID postUuid = createPost(0, actorUuid);
        accept(put(PATH, postUuid), actorUuid, UUID.randomUUID(), true);
        transactionTemplate.executeWithoutResult((TransactionStatus transactionStatus) -> {
            entityManager.persist(new CommentFixture(postUuid, null));
            entityManager.persist(new CommentFixture(postUuid, null));
            entityManager.persist(new CommentFixture(postUuid, LocalDateTime.now()));
        });
        String boardUuid = entityManager.createQuery("select p.boardUuid from PostEntity p where p.uuid = :postUuid", String.class)
                .setParameter("postUuid", postUuid.toString()).getSingleResult();
        mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].postUuid").value(postUuid.toString()))
                .andExpect(jsonPath("$.data.content[0].likeCount").value(1))
                .andExpect(jsonPath("$.data.content[0].commentCount").value(2));
    }

    @Test
    void simultaneousLikesAt100ApplyOneImmediatelyAndCountEachMemberOnce() throws Exception {
        UUID postUuid = createPost(100, UUID.randomUUID());
        List<PostLikeRequestDto> postLikeRequestDtoList = new ArrayList<>();
        for (int index = 0; index < 4; index++) {
            postLikeRequestDtoList.add(new PostLikeRequestDto(postUuid, UUID.randomUUID(), UUID.randomUUID(), true));
        }
        postLikeRequestDtoList.add(postLikeRequestDtoList.get(0));
        ExecutorService executorService = Executors.newFixedThreadPool(4);
        try {
            List<CompletableFuture<Void>> requests = new ArrayList<>();
            for (PostLikeRequestDto postLikeRequestDto : postLikeRequestDtoList) {
                requests.add(CompletableFuture.runAsync(() -> requestPostLikeUseCase.request(postLikeRequestDto), executorService));
            }
            CompletableFuture.allOf(requests.toArray(CompletableFuture<?>[]::new)).get(20, TimeUnit.SECONDS);
        } finally {
            executorService.shutdownNow();
        }
        assertPost(postUuid, actorUuid, 101, false);
        applyPostLikeBatchUseCase.applyBatch(postLikeRequestDtoList);
        applyPostLikeBatchUseCase.applyBatch(postLikeRequestDtoList);
        assertPost(postUuid, actorUuid, 104, false);
        assertThat(events(postUuid)).hasSize(4);
    }

    @Test
    void onlyCommittedNewLikesCreateEventsAndRelikingGetsANewId() throws Exception {
        UUID postUuid = createPost(0, actorUuid);
        UUID likerUuid = UUID.randomUUID();
        UUID requestUuid = UUID.randomUUID();
        transactionTemplate.executeWithoutResult((TransactionStatus transactionStatus) -> {
            requestPostLikeUseCase.request(new PostLikeRequestDto(postUuid, likerUuid, requestUuid, true));
            assertThat(events(postUuid)).hasSize(1);
            transactionStatus.setRollbackOnly();
        });
        assertThat(events(postUuid)).isEmpty();
        assertPost(postUuid, likerUuid, 0, false);
        accept(put(PATH, postUuid), likerUuid, requestUuid, true);
        accept(put(PATH, postUuid), likerUuid, requestUuid, true);
        accept(put(PATH, postUuid), likerUuid, UUID.randomUUID(), true);
        accept(delete(PATH, postUuid), likerUuid, UUID.randomUUID(), false);
        assertThat(events(postUuid)).hasSize(1);
        accept(put(PATH, postUuid), likerUuid, UUID.randomUUID(), true);
        assertThat(events(postUuid)).hasSize(2).extracting(PostLikeOutboxEntity::getEventId).doesNotHaveDuplicates();
    }

    @Test
    void retriesStoredKeyAndEnvelopeAfterMissingAcknowledgement() throws Exception {
        postLikeOutboxPublisher.publishPending();
        org.mockito.Mockito.clearInvocations(kafkaTemplate);
        UUID postUuid = createPost(0, actorUuid);
        UUID likerUuid = UUID.randomUUID();
        accept(put(PATH, postUuid), likerUuid, UUID.randomUUID(), true);
        List<PostLikeOutboxEntity> postLikeOutboxEntityList = events(postUuid);
        assertConfirmation(postLikeOutboxEntityList.get(0), postUuid, likerUuid);
        doReturn(CompletableFuture.failedFuture(new TimeoutException("no acknowledgement")))
                .doCallRealMethod().when(kafkaTemplate).send(eq(CONFIRMED), any(), any());
        assertThatThrownBy(postLikeOutboxPublisher::publishPending).isInstanceOf(IllegalStateException.class);
        assertThat(events(postUuid).get(0).getPublishedAt()).isNull();
        assertPublished(postUuid, postLikeOutboxEntityList);
        postLikeOutboxPublisher.publishPending();
        verify(kafkaTemplate, org.mockito.Mockito.times(2)).send(eq(CONFIRMED), any(), any());
    }

    private List<PostLikeOutboxEntity> events(UUID postUuid) {
        return entityManager.createQuery("""
                select e from PostLikeOutboxEntity e where e.aggregateUuid = :post and e.eventType = :type order by e.id
                """, PostLikeOutboxEntity.class).setParameter("post", postUuid.toString())
                .setParameter("type", PostLikeOutboxEntity.TYPE).getResultList();
    }

    private void assertConfirmation(PostLikeOutboxEntity postLikeOutboxEntity, UUID postUuid, UUID likerUuid) {
        JsonNode jsonNode = jsonMapper.readTree(postLikeOutboxEntity.getPayload());
        assertThat(jsonNode.get("eventType").asString()).isEqualTo("board.post-like.confirmed");
        assertThat(jsonNode.get("eventId").asString()).isEqualTo(postLikeOutboxEntity.getEventId());
        assertThat(jsonNode.get("aggregateUuid").asString()).isEqualTo(postUuid.toString());
        assertThat(Instant.parse(jsonNode.get("occurredAt").asString())).isNotNull();
        assertThat(jsonNode.get("payload").get("actorUuid").asString()).isEqualTo(likerUuid.toString());
        assertThat(jsonNode.get("payload").get("authorUuid").asString()).isEqualTo(actorUuid.toString());
    }

    private void assertPublished(UUID postUuid, List<PostLikeOutboxEntity> postLikeOutboxEntityList) {
        Map<String, Object> properties = KafkaTestUtils.consumerProps(embeddedKafkaBroker, UUID.randomUUID().toString(), false);
        try (KafkaConsumer<String, String> kafkaConsumer = new KafkaConsumer<>(properties,
                new StringDeserializer(), new StringDeserializer())) {
            TopicPartition topicPartition = new TopicPartition(CONFIRMED, 0);
            kafkaConsumer.assign(List.of(topicPartition));
            kafkaConsumer.seek(topicPartition, kafkaConsumer.endOffsets(List.of(topicPartition)).get(topicPartition));
            postLikeOutboxPublisher.publishPending();
            List<String> messages = new ArrayList<>();
            await().pollInSameThread().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
                for (ConsumerRecord<String, String> consumerRecord : kafkaConsumer.poll(Duration.ofMillis(250))) {
                    if (postUuid.toString().equals(consumerRecord.key())) {
                        messages.add(consumerRecord.value());
                    }
                }
                assertThat(messages).containsExactlyElementsOf(postLikeOutboxEntityList.stream()
                        .map(PostLikeOutboxEntity::getPayload).toList());
            });
            assertThat(events(postUuid)).extracting(PostLikeOutboxEntity::getPublishedAt).doesNotContainNull();
        }
    }

    @Entity
    @Table(name = "post_comment")
    static class CommentFixture {
        @Id
        private Long id = UUID.randomUUID().getMostSignificantBits() & Long.MAX_VALUE;
        private String uuid = UUID.randomUUID().toString();
        private String authorUuid = UUID.randomUUID().toString();
        @Column(name = "post_uuid")
        private String postUuid;
        private byte depth;
        private String content = "댓글";
        private LocalDateTime createdAt = LocalDateTime.now();
        @Column(name = "deleted_at")
        private LocalDateTime deletedAt;

        protected CommentFixture() {
        }

        CommentFixture(UUID postUuid, LocalDateTime deletedAt) {
            this.postUuid = postUuid.toString();
            this.deletedAt = deletedAt;
        }
    }

    private UUID createPost(int initialLikes, UUID firstLikerUuid) {
        UUID postUuid = UUID.randomUUID();
        String boardUuid = UUID.randomUUID().toString();
        LocalDateTime createdAt = LocalDateTime.now();
        transactionTemplate.executeWithoutResult((TransactionStatus transactionStatus) -> {
            entityManager.persist(new BoardEntity(boardUuid, "likes-" + boardUuid));
            PostEntity postEntity = new PostEntity(postUuid.toString(), boardUuid, null, actorUuid.toString(), "제목", "본문", createdAt);
            postEntity.adjustLikeCount(initialLikes);
            entityManager.persist(postEntity);
            for (int index = 0; index < initialLikes; index++) {
                UUID seedActorUuid = index == 0 ? firstLikerUuid : UUID.randomUUID();
                entityManager.persist(new PostLikeEntity(postUuid.toString(), seedActorUuid.toString(), null, createdAt));
            }
        });
        return postUuid;
    }

    private void accept(MockHttpServletRequestBuilder request, UUID accountUuid, UUID requestUuid, boolean requestedLiked) throws Exception {
        mockMvc.perform(request.header("X-Account-Id", accountUuid).header("Idempotency-Key", requestUuid))
                .andExpect(status().isAccepted()).andExpect(jsonPath("$.data.requestUuid").value(requestUuid.toString()))
                .andExpect(jsonPath("$.data.requestedLiked").value(requestedLiked));
    }

    private void assertPost(UUID postUuid, UUID accountUuid, int count, boolean liked) throws Exception {
        mockMvc.perform(get("/api/posts/{postUuid}", postUuid).header("X-Account-Id", accountUuid))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.likeCount").value(count))
                .andExpect(jsonPath("$.data.likedByMe").value(liked));
        assertThat(entityManager.createQuery("select count(l) from PostLikeEntity l where l.postUuid = :post", Long.class)
                .setParameter("post", postUuid.toString()).getSingleResult()).isEqualTo((long) count);
    }
}
