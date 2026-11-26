package com.louiekury.board.comment.application.createcomment;

import com.louiekury.board.comment.application.CommentContent;
import com.louiekury.board.comment.application.model.CommentNode;
import com.louiekury.board.comment.application.model.CommentPost;
import com.louiekury.board.comment.application.model.CommentResult;
import com.louiekury.board.comment.application.port.out.CommentStorePort;
import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreateCommentService implements CreateCommentUseCase {
    private final CommentStorePort store;

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CommentResult createComment(String postId, String parentId, String content, String key, AuthorResult author) {
        CommentContent.validateContent(content);
        if (key == null || key.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR);
        }
        CommentPost post = store.post(postId, true);
        String id = UUID.nameUUIDFromBytes((post.getUuid() + ":" + author.getMemberId() + ":" + key)
            .getBytes(StandardCharsets.UTF_8)).toString();
        var existing = store.existing(content, parentId, id);
        if (!existing.isEmpty()) {
            if (!existing.get(0)) {
                throw new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT);
            }
            return store.read(post.getId(), id, author);
        }
        CommentNode parent = parentId == null ? null : store.node(post.getId(), parentId, ErrorCode.INVALID_PARENT);
        if (parent != null && parent.isDeleted()) {
            throw new BusinessException(ErrorCode.INVALID_PARENT);
        }
        int depth = parent == null ? 1 : parent.getDepth() + 1;
        if (depth > 4) {
            throw new BusinessException(ErrorCode.COMMENT_DEPTH_EXCEEDED);
        }
        store.insert(id, post.getId(), parent == null ? null : parent.getId(), author, depth, content);
        String recipient = parent == null ? post.getOwner() : parent.getOwner();
        if (!recipient.equals(author.getMemberId())) {
            String event = UUID.randomUUID().toString();
            String type = parent == null ? "COMMENT" : "REPLY";
            store.notify(event, type, post.getUuid(), id, recipient, author.getMemberId());
        }
        return store.read(post.getId(), id, author);
    }
}
