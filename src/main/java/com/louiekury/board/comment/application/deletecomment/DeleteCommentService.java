package com.louiekury.board.comment.application.deletecomment;

import com.louiekury.board.comment.application.CommentOwnership;
import com.louiekury.board.comment.application.model.CommentNode;
import com.louiekury.board.comment.application.model.CommentPost;
import com.louiekury.board.comment.application.port.out.CommentStorePort;
import com.louiekury.board.post.application.model.AuthorResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeleteCommentService implements DeleteCommentUseCase {
    private final CommentStorePort store;

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteComment(String id, AuthorResult author) {
        CommentPost post = store.containingPost(id, true);
        CommentNode target = CommentOwnership.owned(store, post, id, author);
        store.markDeleted(target.getId());
    }
}
