package com.louiekury.board.post.adapter.out.persistence;

import com.louiekury.board.post.application.createpost.CreatePostCommand;
import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.post.application.model.CategoryResult;
import com.louiekury.board.post.application.model.MediaReference;
import com.louiekury.board.post.application.model.PostResult;
import com.louiekury.board.post.application.port.out.CreatePostPort;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Repository
@RequiredArgsConstructor
class PostPersistenceAdapter implements CreatePostPort {

    private final JdbcTemplate jdbc;
    private final PostJpaRepository posts;
    private final ObjectMapper objectMapper;

    @Override
    public Optional<PostResult> getPreviousPost(CreatePostCommand command) {
        return jdbc.query("""
            SELECT * FROM post_create_request WHERE author_uuid = ? AND key_hash = ?
            """, row -> row.next() ? getMatchingPost(command, row) : Optional.empty(),
            command.getAuthor().getMemberId(), RequestDigest.key(command.getKey()));
    }

    @Override
    public Optional<PostResult> getPreviousPostForUpdate(CreatePostCommand command) {
        String key = RequestDigest.key(command.getKey());
        String input = RequestDigest.payload(command);
        String authorId = command.getAuthor().getMemberId();
        jdbc.update("""
            INSERT INTO post_create_request (author_uuid, key_hash, input_hash) VALUES (?, ?, ?)
            ON DUPLICATE KEY UPDATE key_hash = post_create_request.key_hash
            """, authorId, key, input);
        return jdbc.queryForObject("""
            SELECT * FROM post_create_request WHERE author_uuid = ? AND key_hash = ? FOR UPDATE
            """, (row, index) -> getMatchingPost(command, row), authorId, key);
    }

    @Override
    public PostResult createPost(CreatePostCommand command) {
        String postId = UUID.randomUUID().toString();
        OffsetDateTime created = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS);
        String authorId = command.getAuthor().getMemberId();
        CategoryResult category = jdbc.query("""
            SELECT b.id AS board_id, c.id AS category_id, b.uuid AS board_uuid, c.uuid, c.name
            FROM board b CROSS JOIN category c WHERE b.uuid = ? AND c.uuid = ?
            """, row -> {
                if (!row.next() || !command.getBoardId().equals(row.getString("board_uuid"))
                        || !command.getCategoryId().equals(row.getString("uuid"))) {
                    throw new BusinessException(ErrorCode.VALIDATION_ERROR);
                }
                posts.saveAndFlush(new PostJpaEntity(postId, row.getLong("board_id"), row.getLong("category_id"),
                    authorId, command.getTitle(), command.getContent(), created.toLocalDateTime()));
                return CategoryResult.of(row.getString("uuid"), row.getString("name"));
            }, command.getBoardId(), command.getCategoryId());
        AuthorResult author = command.getAuthor();
        String media = author.getProfileMedia() == null ? null : objectMapper.writeValueAsString(author.getProfileMedia());
        jdbc.update("""
            UPDATE post_create_request SET post_uuid = ?, created_at = ?, category_name = ?,
                author_nickname = ?, profile_media = ? WHERE author_uuid = ? AND key_hash = ?
            """, postId, created.toLocalDateTime(), category.getName(), author.getNickname(), media,
            authorId, RequestDigest.key(command.getKey()));
        return PostResult.of(postId, command.getBoardId(), category, command.getTitle(), command.getContent(),
            author, created);
    }

    private Optional<PostResult> getMatchingPost(CreatePostCommand command, ResultSet row) throws SQLException {
        if (!RequestDigest.payload(command).equals(row.getString("input_hash"))) {
            throw new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT);
        }
        return Optional.ofNullable(restore(command, row));
    }

    private PostResult restore(CreatePostCommand command, ResultSet row) throws SQLException {
        String postId = row.getString("post_uuid");
        if (postId == null) {
            return null;
        }
        String mediaJson = row.getString("profile_media");
        MediaReference media = null;
        if (mediaJson != null) {
            JsonNode node = objectMapper.readTree(mediaJson);
            media = MediaReference.of(node.get("mediaId").asString(), node.get("fileName").asString(),
                node.get("contentType").asString(), node.get("fileSize").asLong(), node.get("fileUrl").asString());
        }
        AuthorResult author = AuthorResult.of(command.getAuthor().getMemberId(), row.getString("author_nickname"), media);
        CategoryResult category = CategoryResult.of(command.getCategoryId(), row.getString("category_name"));
        LocalDateTime created = row.getObject("created_at", LocalDateTime.class);
        return PostResult.of(postId, command.getBoardId(), category, command.getTitle(), command.getContent(), author,
            created.atOffset(ZoneOffset.UTC));
    }
}
