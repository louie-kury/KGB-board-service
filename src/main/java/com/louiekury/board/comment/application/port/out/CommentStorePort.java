package com.louiekury.board.comment.application.port.out;

import com.louiekury.board.comment.application.model.CommentNode;
import com.louiekury.board.comment.application.model.CommentPost;
import com.louiekury.board.comment.application.model.CommentResult;
import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.shared.exception.ErrorCode;
import java.util.List;

public interface CommentStorePort {

    CommentPost post(String id, boolean lock);

    CommentPost containingPost(String id, boolean lock);

    CommentNode node(long post, String id, ErrorCode missing);

    CommentResult read(long post, String id, AuthorResult viewer);

    List<Boolean> existing(String content, String parentId, String id);

    void insert(String id, long post, Long parent, AuthorResult author, int depth, String content);

    void notify(String event, String type, String post, String id, String recipient, String actor);

    long count(long post, Long parent);

    List<CommentResult> rows(long post, Long parent, int page, int size, AuthorResult viewer);

    void updateContent(long id, String content);

    void markDeleted(long id);
}
