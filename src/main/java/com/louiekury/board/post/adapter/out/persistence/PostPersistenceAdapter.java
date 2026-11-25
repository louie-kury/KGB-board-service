package com.louiekury.board.post.adapter.out.persistence;

import com.louiekury.board.post.application.createpost.CreatePostCommand;
import com.louiekury.board.post.application.model.CategoryResult;
import com.louiekury.board.post.application.model.PostResult;
import com.louiekury.board.post.application.port.out.CreatePostPort;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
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
            INSERT INTO post (uuid, board_id, category_id, author_uuid, author_profile, title, content, created_at)
            SELECT ?, b.id, c.id, ?, ?, ?, ?, UTC_TIMESTAMP()
            FROM board b CROSS JOIN category c
            WHERE b.uuid = BINARY ? AND c.uuid = BINARY ?
            ON DUPLICATE KEY UPDATE uuid = post.uuid
            """, id, command.getAuthor().getMemberId(), json.writeValueAsString(command.getAuthor()), command.getTitle(), command.getContent(),
            command.getBoardId(), command.getCategoryId());
        return findMatchingPost(command, id)
            .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_ERROR));
    }

    private Optional<PostResult> findMatchingPost(CreatePostCommand command, String id) {
        return jdbc.query("""
            SELECT b.uuid AS board_uuid, c.uuid AS category_uuid, c.name, p.title, p.content, p.created_at,
                   p.deleted_at, p.author_uuid
            FROM post p JOIN board b ON b.id = p.board_id JOIN category c ON c.id = p.category_id
            WHERE p.uuid = ?
            """, row -> {
                if (!row.next()) {
                    return Optional.empty();
                }
                if (!command.getAuthor().getMemberId().equals(row.getString("author_uuid"))
                    || !command.getBoardId().equals(row.getString("board_uuid"))
                    || !command.getCategoryId().equals(row.getString("category_uuid"))
                    || !command.getTitle().equals(row.getString("title"))
                    || !command.getContent().equals(row.getString("content"))
                    || !command.getMediaIds().isEmpty() || row.getTimestamp("deleted_at") != null) {
                    throw new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT);
                }
                var category = CategoryResult.of(row.getString("category_uuid"), row.getString("name"));
                var created = row.getObject("created_at", LocalDateTime.class).atOffset(ZoneOffset.UTC);
                return Optional.of(PostResult.of(id, command.getBoardId(), category, command.getTitle(),
                    command.getContent(), command.getAuthor(), created));
            }, id);
    }

    private static String postId(CreatePostCommand command) {
        String name = command.getAuthor().getMemberId() + ":" + command.getKey();
        return UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)).toString();
    }
}
