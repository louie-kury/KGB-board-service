package com.louiekury.board.post.adapter.out.persistence;

import com.louiekury.board.board.adapter.out.persistence.QBoardJpaEntity;
import com.louiekury.board.comment.adapter.out.persistence.QCommentJpaEntity;
import com.louiekury.board.global.persistence.AuthorProfileSnapshot;
import com.louiekury.board.post.application.getposts.PostPageResult;
import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.post.application.model.CategoryResult;
import com.louiekury.board.post.application.model.PostDetailResult;
import com.louiekury.board.post.application.model.PostListItemResult;
import com.louiekury.board.post.application.port.out.ManagePostPort;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.Expression;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.JPQLQuery;
import com.querydsl.jpa.JPQLTemplates;
import com.querydsl.jpa.impl.JPAQuery;
import jakarta.persistence.EntityManager;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

@Repository
@RequiredArgsConstructor
class PostQueryAdapter implements ManagePostPort {
    private static final QPostJpaEntity post = QPostJpaEntity.postJpaEntity;
    private static final QBoardJpaEntity board = QBoardJpaEntity.boardJpaEntity;
    private static final QCategoryJpaEntity category = QCategoryJpaEntity.categoryJpaEntity;
    private static final QPostLikeJpaEntity like = QPostLikeJpaEntity.postLikeJpaEntity;
    private static final QCommentJpaEntity comment = QCommentJpaEntity.commentJpaEntity;

    private static final QPostViewCountJpaEntity views = QPostViewCountJpaEntity.postViewCountJpaEntity;

    private static final JPQLQuery<Long> likes = JPAExpressions.select(like.id.count())
        .from(like).where(like.postId.eq(post.id));
    private static final JPQLQuery<Long> comments = JPAExpressions.select(comment.id.count())
        .from(comment).where(comment.postId.eq(post.id), comment.deletedAt.isNull());

    private final EntityManager em;
    private final PostJpaRepository posts;
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    private JPAQuery<?> query() {
        return new JPAQuery<>(em, JPQLTemplates.DEFAULT);
    }

    private JPAQuery<?> visiblePosts() {
        return query().from(post)
            .leftJoin(views).on(views.postUuid.eq(post.uuid))
            .join(board).on(board.id.eq(post.boardId))
            .join(category).on(category.id.eq(post.categoryId))
            .where(post.deletedAt.isNull());
    }

    @Override
    public PostPageResult getPosts(String boardId, String categoryId, int page, int size, AuthorResult viewer) {
        if (!boardId.equals(query().select(board.uuid).from(board).where(board.uuid.eq(boardId)).fetchOne())
                || categoryId != null && !categoryId.equals(query().select(category.uuid).from(category)
                    .where(category.uuid.eq(categoryId)).fetchOne())) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        var filter = board.uuid.eq(boardId);
        if (categoryId != null) {
            filter = filter.and(category.uuid.eq(categoryId));
        }
        long total = visiblePosts().select(post.id.count()).where(filter).fetchOne();
        var liked = likedBy(viewer);
        var items = projection(liked, false).where(filter).orderBy(post.createdAt.desc(), post.id.desc())
            .offset((long) page * size).limit(size).fetch().stream()
            .map(row -> item(row, liked, viewer)).toList();
        long pages = (total + size - 1) / size;
        return PostPageResult.of(items, page, size, total, pages, (long) page + 1 < pages);
    }

    private BooleanExpression likedBy(AuthorResult viewer) {
        var member = viewer == null ? like.actorUuid.isNull() : like.actorUuid.eq(viewer.getMemberId());
        return JPAExpressions.selectOne().from(like).where(like.postId.eq(post.id), member).exists();
    }

    private JPAQuery<Tuple> projection(BooleanExpression liked, boolean detail) {
        var fields = new ArrayList<Expression<?>>(List.of(
            post.uuid, board.uuid, category.uuid, category.name, post.title, post.authorUuid,
            post.authorProfile, views.viewCount, post.createdAt, post.updatedAt, likes, comments, liked));
        if (detail) {
            fields.add(post.content);
        }
        return visiblePosts().select(fields.toArray(Expression<?>[]::new));
    }

    @Override
    public PostDetailResult getPost(String id, AuthorResult viewer) {
        var liked = likedBy(viewer);
        var row = projection(liked, true).where(post.uuid.eq(id)).fetchOne();
        if (row == null || !id.equals(row.get(post.uuid))) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return new PostDetailResult(item(row, liked, viewer), row.get(post.content));
    }

    private PostListItemResult item(Tuple row, BooleanExpression liked, AuthorResult viewer) {
        String profile = row.get(post.authorProfile);
        AuthorResult author = AuthorProfileSnapshot.read(json, profile, row.get(post.authorUuid));
        var updated = row.get(post.updatedAt);
        return PostListItemResult.of(row.get(post.uuid), row.get(board.uuid),
            CategoryResult.of(row.get(category.uuid), row.get(category.name)), row.get(post.title),
            author, row.get(likes), java.util.Objects.requireNonNullElse(row.get(views.viewCount), 1L), row.get(comments), viewer == null ? null : row.get(liked),
            row.get(post.createdAt).atOffset(ZoneOffset.UTC), updated == null ? null : updated.atOffset(ZoneOffset.UTC));
    }

    @Override
    public long countView(String id) {
        // 작성 시 조회수는 1이며, 첫 상세 조회에서 카운터 행을 2로 생성한다.
        jdbc.update("""
            INSERT INTO post_view_count (post_uuid, view_count) VALUES (?, 2)
            ON DUPLICATE KEY UPDATE view_count = view_count + 1
            """, id);
        return jdbc.queryForObject("SELECT view_count FROM post_view_count WHERE post_uuid=?", Long.class, id);
    }

    @Override
    public String getOwner(String id) {
        return posts.findByUuidAndDeletedAtIsNull(id).filter(entity -> id.equals(entity.getUuid()))
            .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND)).getAuthorUuid();
    }

    private PostJpaEntity locked(String id) {
        return posts.findLockedByUuidAndDeletedAtIsNull(id).filter(entity -> id.equals(entity.getUuid()))
            .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    @Override
    public String getOwnerForUpdate(String id) {
        return locked(id).getAuthorUuid();
    }

    @Override
    public void updatePost(String id, String title, String content) {
        locked(id).update(title, content);
    }

    @Override
    public void deletePost(String id) {
        locked(id).markDeleted();
    }
}
