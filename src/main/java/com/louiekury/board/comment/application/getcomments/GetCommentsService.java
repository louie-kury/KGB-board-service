package com.louiekury.board.comment.application.getcomments;

import com.louiekury.board.comment.application.model.CommentNode;
import com.louiekury.board.comment.application.model.CommentPageResult;
import com.louiekury.board.comment.application.model.CommentPost;
import com.louiekury.board.comment.application.model.CommentResult;
import com.louiekury.board.comment.application.port.out.CommentStorePort;
import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetCommentsService implements GetCommentsUseCase {
    private final CommentStorePort store;

    @Override
    @Transactional(readOnly = true)
    public CommentPageResult getComments(String postId, String parentId, int page, int size, AuthorResult viewer) {
        if (page < 0 || size < 1 || size > 100) {
            throw new BusinessException(ErrorCode.INVALID_FILTER);
        }
        CommentPost post = parentId == null ? store.post(postId, false) : store.containingPost(parentId, false);
        Long parent = null;
        if (parentId != null) {
            CommentNode node = store.node(post.getId(), parentId, ErrorCode.NOT_FOUND);
            if (node.isDeleted()) store.read(post.getId(), parentId, viewer);
            parent = node.getId();
        }
        long total = store.count(post.getId(), parent);
        List<CommentResult> rows = store.rows(post.getId(), parent, page, size, viewer);
        long pages = (total + size - 1) / size;
        return CommentPageResult.of(rows, page, size, total, pages,(long) page + 1 < pages);
    }
}
