package com.louiekury.board.comment.adapter.out.persistence;

import com.louiekury.board.comment.application.model.CommentNode;
import com.louiekury.board.comment.application.model.CommentPost;
import com.louiekury.board.comment.application.model.CommentResult;
import com.louiekury.board.comment.application.port.out.CommentStorePort;
import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import com.louiekury.board.post.adapter.out.persistence.PostJpaRepository;
import com.louiekury.board.post.adapter.out.persistence.PostJpaEntity;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Objects;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

@Repository
@RequiredArgsConstructor
class CommentPersistenceAdapter implements CommentStorePort {
    private final CommentJpaRepository comments;
    private final PostJpaRepository posts;
    private final EntityManager em;
    private final CommentTreeQueries tree;
    private final ObjectMapper json;

    @Override
    public List<Boolean> existing(String content, String parentId, String id) {
        return comments.findByUuid(id).stream().map(comment -> {
            String parent = comment.getParentCommentId() == null ? null
                : comments.getReferenceById(comment.getParentCommentId()).getUuid();
            return comment.getDeletedAt() == null && hash(content).equals(comment.getCreationHash())
                && Objects.equals(parent, parentId);
        }).toList();
    }

    private static String hash(String content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Override
    public void insert(String id, long post, Long parent, AuthorResult author, int depth, String content) {
        comments.saveAndFlush(new CommentJpaEntity(id, post, parent, author.getMemberId(),
            json.writeValueAsString(author), depth, content, hash(content)));
    }

    @Override
    public void notify(String event, String type, String post, String id, String recipient, String actor) {
        String payload = json.writeValueAsString(Map.of("eventId", event, "type", type, "postId", post,
            "commentId", id, "recipientId", recipient, "actorId", actor));
        em.persist(new CommentOutboxJpaEntity(event, type, id, payload));
    }

    @Override
    public long count(long post, Long parent) {
        return tree.count(post, parent);
    }

    @Override
    public List<CommentResult> rows(long post, Long parent, int page, int size, AuthorResult viewer) {
        return tree.rows(post, parent, page, size, viewer);
    }

    @Override
    public void updateContent(long id, String content) {
        comments.getReferenceById(id).updateContent(content);
        // The recursive JDBC read in this transaction must observe this edit.
        comments.flush();
    }

    @Override
    public void markDeleted(long id) {
        comments.getReferenceById(id).markDeleted();
    }

    private CommentJpaEntity comment(String uuid, ErrorCode missing) {
        return comments.findByUuid(uuid).filter(entity -> uuid.equals(entity.getUuid()))
            .orElseThrow(() -> new BusinessException(missing));
    }

    @Override
    public CommentNode node(long post, String id, ErrorCode missing) {
        var entity = comment(id, missing);
        if (entity.getPostId() != post) throw new BusinessException(missing);
        return CommentNode.of(entity.getId(), entity.getUuid(), entity.getDepth(),
            entity.getAuthorUuid(), entity.getDeletedAt() != null);
    }

    @Override
    public CommentPost containingPost(String id, boolean lock) {
        // Fetch only the reference before taking the post lock. Load mutable comment state after it.
        long postId = comments.findProjectedByUuid(id).filter(ref -> id.equals(ref.getUuid()))
            .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND)).getPostId();
        var found = lock ? posts.findLockedByIdAndDeletedAtIsNull(postId)
            : posts.findById(postId).filter(entity -> entity.getDeletedAt() == null);
        return toPost(found.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND)));
    }

    @Override
    public CommentPost post(String id, boolean lock) {
        var found = lock ? posts.findLockedByUuidAndDeletedAtIsNull(id) : posts.findByUuidAndDeletedAtIsNull(id);
        return toPost(found.filter(entity -> id.equals(entity.getUuid()))
            .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND)));
    }

    private CommentPost toPost(PostJpaEntity entity) {
        return CommentPost.of(entity.getId(), entity.getUuid(), entity.getAuthorUuid());
    }

    @Override
    public CommentResult read(long post, String id, AuthorResult viewer) {
        return tree.read(post, id, viewer);
    }
}
