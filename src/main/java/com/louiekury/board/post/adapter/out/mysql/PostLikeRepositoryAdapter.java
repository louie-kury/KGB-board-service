package com.louiekury.board.post.adapter.out.mysql;

import com.louiekury.board.post.adapter.out.mysql.entity.PostEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.PostLikeEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.PostLikeOutboxEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.ReactionRequestEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.ReactionRequestId;
import com.louiekury.board.post.adapter.out.mysql.repository.PostRepository;
import com.louiekury.board.post.application.port.in.dto.PostLikeRequestDto;
import com.louiekury.board.post.application.port.out.PostLikeRepositoryPort;
import com.louiekury.board.post.domain.exception.PostNotFoundException;
import com.louiekury.board.post.domain.model.PostDomain;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Repository
public class PostLikeRepositoryAdapter implements PostLikeRepositoryPort {

    private final PostRepository postRepository;
    private final EntityManager entityManager;
    private final JsonMapper jsonMapper;

    public PostLikeRepositoryAdapter(PostRepository postRepository, EntityManager entityManager, JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
        this.postRepository = postRepository;
        this.entityManager = entityManager;
    }

    @Override
    public boolean reserveForKafkaOrApply(PostLikeRequestDto postLikeRequestDto, int immediateLimit) {
        String postUuid = postLikeRequestDto.getPostUuid().toString();
        // MySQL은 조건에서 제외된 행에도 공유 잠금을 잡을 수 있다. 즉시 경로는 처음부터 쓰기 잠금을 잡는다.
        PostEntity postEntity = lockPost(postUuid, immediateLimit);
        ReactionRequestId reactionRequestId = requestId(postLikeRequestDto);
        if (entityManager.find(ReactionRequestEntity.class, reactionRequestId) != null) {
            return false;
        }
        entityManager.persist(new ReactionRequestEntity(reactionRequestId));
        entityManager.flush();
        if (postEntity.getLikeCount() > immediateLimit) {
            return true;
        }

        // 같은 회원의 이전 Kafka 명령보다 이번 즉시 반영이 나중이다.
        entityManager.createQuery("""
                update ReactionRequestEntity r set r.batchId = :batch
                where r.reactionRequestId.reactionKey = :key and r.batchId = :pending
                """).setParameter("batch", UUID.randomUUID().toString())
                .setParameter("key", reactionRequestId.getReactionKey())
                .setParameter("pending", ReactionRequestEntity.PENDING).executeUpdate();
        applyStates(postEntity, Map.of(postLikeRequestDto.getActorUuid().toString(), postLikeRequestDto.isRequestedLiked()));
        return false;
    }

    private PostEntity lockPost(String postUuid, int immediateLimit) {
        if (postRepository.existsByUuidAndDeletedAtIsNullAndLikeCountGreaterThan(postUuid, immediateLimit)) {
            PostEntity popularPostEntity = postRepository.findPopularForShare(postUuid, immediateLimit).orElse(null);
            if (popularPostEntity != null) {
                return popularPostEntity;
            }
        }
        return postRepository.findByUuidAndDeletedAtIsNull(postUuid).orElseThrow(PostNotFoundException::new);
    }

    @Override
    public boolean hasRequest(PostLikeRequestDto postLikeRequestDto) {
        return entityManager.find(ReactionRequestEntity.class, requestId(postLikeRequestDto)) != null;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void applyBatch(List<PostLikeRequestDto> postLikeRequestDtoList) {
        Map<UUID, List<PostLikeRequestDto>> requestsByPost = new TreeMap<>();
        for (PostLikeRequestDto postLikeRequestDto : postLikeRequestDtoList) {
            requestsByPost.computeIfAbsent(postLikeRequestDto.getPostUuid(), (UUID postUuid) -> new ArrayList<>())
                    .add(postLikeRequestDto);
        }
        String batchId = UUID.randomUUID().toString();
        requestsByPost.forEach((UUID postUuid, List<PostLikeRequestDto> groupedPostLikeRequestDtoList) ->
                postRepository.findByUuidAndDeletedAtIsNull(postUuid.toString()).ifPresent((PostEntity postEntity) ->
                        applyPending(postEntity, groupedPostLikeRequestDtoList, batchId)));
    }

    private void applyPending(PostEntity postEntity, List<PostLikeRequestDto> postLikeRequestDtoList, String batchId) {
        Map<ReactionRequestId, PostLikeRequestDto> requestsById = new LinkedHashMap<>();
        for (PostLikeRequestDto postLikeRequestDto : postLikeRequestDtoList) {
            requestsById.putIfAbsent(requestId(postLikeRequestDto), postLikeRequestDto);
        }
        List<ReactionRequestId> pendingReactionRequestIdList = entityManager.createQuery("""
                select r.reactionRequestId from ReactionRequestEntity r where r.reactionRequestId in :ids and r.batchId = :pending
                """, ReactionRequestId.class).setParameter("ids", requestsById.keySet())
                .setParameter("pending", ReactionRequestEntity.PENDING).getResultList();
        if (pendingReactionRequestIdList.isEmpty()) {
            return;
        }
        entityManager.createQuery("update ReactionRequestEntity r set r.batchId = :batch where r.reactionRequestId in :ids")
                .setParameter("batch", batchId).setParameter("ids", pendingReactionRequestIdList).executeUpdate();
        // DB 조회 순서와 무관하게 해당 게시글의 Kafka 기록 순서를 유지한다.
        requestsById.keySet().retainAll(new HashSet<>(pendingReactionRequestIdList));
        Map<String, Boolean> likedByActor = new HashMap<>();
        for (PostLikeRequestDto postLikeRequestDto : requestsById.values()) {
            likedByActor.put(postLikeRequestDto.getActorUuid().toString(), postLikeRequestDto.isRequestedLiked());
        }
        applyStates(postEntity, likedByActor);
    }

    private void applyStates(PostEntity postEntity, Map<String, Boolean> likedByActor) {
        List<PostLikeEntity> postLikeEntityList = entityManager.createQuery("""
                select l from PostLikeEntity l where l.postUuid = :post and l.actorUuid in :actors
                """, PostLikeEntity.class).setParameter("post", postEntity.getUuid())
                .setParameter("actors", likedByActor.keySet()).getResultList();
        Map<String, PostLikeEntity> likesByActor = new HashMap<>();
        for (PostLikeEntity postLikeEntity : postLikeEntityList) {
            likesByActor.put(postLikeEntity.getActorUuid(), postLikeEntity);
        }

        int delta = 0;
        for (Map.Entry<String, Boolean> entry : likedByActor.entrySet()) {
            PostLikeEntity postLikeEntity = likesByActor.get(entry.getKey());
            if (entry.getValue() && postLikeEntity == null) {
                entityManager.persist(new PostLikeEntity(postEntity.getUuid(), entry.getKey(), null, PostDomain.now().toLocalDateTime()));
                entityManager.persist(new PostLikeOutboxEntity(postEntity, entry.getKey(), jsonMapper));
                delta++;
            } else if (!entry.getValue() && postLikeEntity != null) {
                entityManager.remove(postLikeEntity);
                delta--;
            }
        }
        postEntity.adjustLikeCount(delta);
    }

    private ReactionRequestId requestId(PostLikeRequestDto postLikeRequestDto) {
        String reactionKey = "post:" + postLikeRequestDto.getPostUuid() + ":" + postLikeRequestDto.getActorUuid();
        return new ReactionRequestId(reactionKey, postLikeRequestDto.getRequestUuid().toString());
    }
}
