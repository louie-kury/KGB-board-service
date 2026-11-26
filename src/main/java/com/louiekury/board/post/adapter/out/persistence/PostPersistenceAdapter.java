package com.louiekury.board.post.adapter.out.persistence;

import com.louiekury.board.post.application.createpost.CreatePostCommand;
import com.louiekury.board.post.application.model.CategoryResult;
import com.louiekury.board.post.application.model.PostResult;
import com.louiekury.board.post.application.port.out.CreatePostPort;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.global.persistence.AuthorProfileSnapshot;
import com.louiekury.board.board.adapter.out.persistence.QBoardJpaEntity;
import com.querydsl.jpa.JPQLTemplates;
import com.querydsl.jpa.impl.JPAQuery;
import jakarta.persistence.EntityManager;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
class PostPersistenceAdapter implements CreatePostPort {

    private final JdbcTemplate jdbc;
    private final EntityManager em;
    private final tools.jackson.databind.ObjectMapper json;

    @Override
    public Optional<PostResult> getPreviousPost(CreatePostCommand command) {
        return findMatchingPost(command, postId(command));
    }

    @Override
    @Transactional
    public PostResult createPost(CreatePostCommand command) {
        String id = postId(command);
        // A concurrent retry waits on the existing unique post UUID without changing its contents.
        jdbc.update("""
            INSERT INTO post (uuid, board_id, category_id, author_uuid, author_profile, title, content, creation_snapshot, created_at)
            SELECT ?, b.id, c.id, ?, ?, ?, ?, JSON_OBJECT('title', ?, 'content', ?, 'category', c.name), UTC_TIMESTAMP()
            FROM board b CROSS JOIN category c
            WHERE b.uuid = BINARY ? AND c.uuid = BINARY ?
            ON DUPLICATE KEY UPDATE uuid = post.uuid
            """, id, command.getAuthor().getMemberId(), json.writeValueAsString(command.getAuthor()), command.getTitle(), command.getContent(),
            command.getTitle(), command.getContent(), command.getBoardId(), command.getCategoryId());
        return findMatchingPost(command, id)
            .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_ERROR));
    }

    private Optional<PostResult> findMatchingPost(CreatePostCommand command, String id) {
        var post = QPostJpaEntity.postJpaEntity;
        var board = QBoardJpaEntity.boardJpaEntity;
        var category = QCategoryJpaEntity.categoryJpaEntity;
        var row = new JPAQuery<>(em, JPQLTemplates.DEFAULT)
            .select(board.uuid, category.uuid, category.name, post.title, post.content, post.creationSnapshot,
                post.authorUuid, post.authorProfile, post.createdAt, post.deletedAt)
            .from(post).join(board).on(board.id.eq(post.boardId))
            .join(category).on(category.id.eq(post.categoryId))
            .where(post.uuid.eq(id)).fetchOne();
        if (row == null) {
            return Optional.empty();
        }
        // 작성 후 제목이나 본문이 바뀌어도 최초 요청을 식별할 수 있도록 작성 시점의 값과 비교한다.
        String snapshot = row.get(post.creationSnapshot);
        var original = snapshot == null
            ? new CreationSnapshot(row.get(post.title), row.get(post.content), row.get(category.name))
            : json.readValue(snapshot, CreationSnapshot.class);
        if (!command.getAuthor().getMemberId().equals(row.get(post.authorUuid))
                || !command.getBoardId().equals(row.get(board.uuid))
                || !command.getCategoryId().equals(row.get(category.uuid))
                || !command.getTitle().equals(original.title()) || !command.getContent().equals(original.content())
                || !command.getMediaIds().isEmpty() || row.get(post.deletedAt) != null) {
            throw new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT);
        }
        String profile = row.get(post.authorProfile);
        AuthorResult author = AuthorProfileSnapshot.read(json, profile, row.get(post.authorUuid));
        return Optional.of(PostResult.of(id, command.getBoardId(),
            CategoryResult.of(command.getCategoryId(), original.category()), original.title(), original.content(),
            author, row.get(post.createdAt).atOffset(ZoneOffset.UTC)));
    }

    private record CreationSnapshot(String title, String content, String category) {}

    private static String postId(CreatePostCommand command) {
        String name = command.getAuthor().getMemberId() + ":" + command.getKey();
        return UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)).toString();
    }
}
