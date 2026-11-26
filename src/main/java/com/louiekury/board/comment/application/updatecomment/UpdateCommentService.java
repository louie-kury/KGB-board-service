package com.louiekury.board.comment.application.updatecomment;

import com.louiekury.board.comment.application.CommentContent;
import com.louiekury.board.comment.application.CommentOwnership;
import com.louiekury.board.comment.application.model.CommentNode;
import com.louiekury.board.comment.application.model.CommentPost;
import com.louiekury.board.comment.application.model.CommentResult;
import com.louiekury.board.comment.application.port.out.CommentStorePort;
import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdateCommentService implements UpdateCommentUseCase {
    private final CommentStorePort store;

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CommentResult updateComment(String id, String content, AuthorResult author) {
        CommentContent.validateContent(content);
        CommentPost post = store.containingPost(id, true);
        CommentNode target = CommentOwnership.owned(store, post, id, author);
        long replies = store.count(post.getId(), target.getId());
        if (replies > 0) {
            throw new BusinessException(ErrorCode.COMMENT_HAS_REPLIES);
        }
        store.updateContent(target.getId(), content);
        return store.read(post.getId(), id, author);
    }
}
