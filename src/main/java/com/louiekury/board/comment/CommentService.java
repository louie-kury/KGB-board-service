package com.louiekury.board.comment;

import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class CommentService {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    private record Post(long id, String uuid, String owner) {}
    private record Node(long id, String uuid, int depth, String owner, boolean deleted) {}
    record Comment(String commentId, String postId, String parentCommentId, int depth, JsonNode author,
                   String content, boolean deleted, long likeCount, long replyCount, Boolean likedByMe,
                   OffsetDateTime createdAt, OffsetDateTime updatedAt) {}
    record Page(List<Comment> content, int page, int size, long totalElements, long totalPages, boolean hasNext) {}

    // Keep all live nodes and their ancestors so deleted branches disappear bottom-up.
    private static final String VISIBLE = """
        WITH RECURSIVE visible(id,parent_comment_id) AS (
            SELECT id,parent_comment_id FROM post_comment WHERE post_id=? AND deleted_at IS NULL
            UNION DISTINCT
            SELECT c.id,c.parent_comment_id FROM post_comment c JOIN visible v ON c.id=v.parent_comment_id
        )
        """;
    private static final String ROWS = """
        SELECT c.*,p.uuid post_uuid,parent.uuid parent_uuid,
               (SELECT COUNT(*) FROM visible v WHERE v.parent_comment_id=c.id) replies,
               (SELECT COUNT(*) FROM comment_like l WHERE l.comment_id=c.id) likes,
               EXISTS(SELECT 1 FROM comment_like l WHERE l.comment_id=c.id AND l.actor_uuid=?) liked
        FROM visible v JOIN post_comment c ON c.id=v.id JOIN post p ON p.id=c.post_id
        LEFT JOIN post_comment parent ON parent.id=c.parent_comment_id
        """;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Comment create(String postId, String parentId, String content, String key, AuthorResult author) {
        validateContent(content);
        if (key == null || key.isBlank()) throw new BusinessException(ErrorCode.VALIDATION_ERROR);
        Post post = post(postId, true);
        String id = UUID.nameUUIDFromBytes((post.uuid + ":" + author.getMemberId() + ":" + key)
            .getBytes(StandardCharsets.UTF_8)).toString();
        var existing = jdbc.query("""
            SELECT c.deleted_at IS NULL AND c.creation_hash=SHA2(?,256) AND (parent.uuid <=> BINARY ?) matches_request
            FROM post_comment c LEFT JOIN post_comment parent ON parent.id=c.parent_comment_id WHERE c.uuid=?
            """, (rs,i) -> rs.getBoolean(1), content, parentId, id);
        if (!existing.isEmpty()) {
            if (!existing.get(0)) throw new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT);
            return read(post.id, id, author);
        }
        Node parent = parentId == null ? null : node(post.id, parentId, ErrorCode.INVALID_PARENT);
        if (parent != null && parent.deleted) throw new BusinessException(ErrorCode.INVALID_PARENT);
        int depth = parent == null ? 1 : parent.depth + 1;
        if (depth > 4) throw new BusinessException(ErrorCode.COMMENT_DEPTH_EXCEEDED);
        jdbc.update("""
            INSERT INTO post_comment(uuid,post_id,parent_comment_id,author_uuid,author_profile,depth,content,creation_hash,created_at)
            VALUES (?,?,?,?,?,?,?,SHA2(?,256),UTC_TIMESTAMP())
            """, id, post.id, parent == null ? null : parent.id, author.getMemberId(), json.writeValueAsString(author),
            depth, content, content);
        String recipient = parent == null ? post.owner : parent.owner;
        if (!recipient.equals(author.getMemberId())) {
            String event = UUID.randomUUID().toString();
            String type = parent == null ? "COMMENT" : "REPLY";
            String payload = json.writeValueAsString(Map.of("eventId", event, "type", type, "postId", post.uuid,
                "commentId", id, "recipientId", recipient, "actorId", author.getMemberId()));
            jdbc.update("""
                INSERT INTO outbox(event_id,event_type,aggregate_uuid,payload,occurred_at)
                VALUES (?,?,?,?,UTC_TIMESTAMP(6))
                """, event, type, id, payload);
        }
        return read(post.id, id, author);
    }

    @Transactional(readOnly = true)
    public Page page(String postId, String parentId, int page, int size, AuthorResult viewer) {
        if (page < 0 || size < 1 || size > 100) throw new BusinessException(ErrorCode.INVALID_FILTER);
        Post post = parentId == null ? post(postId, false) : containingPost(parentId, false);
        Long parent = null;
        if (parentId != null) {
            Node node = node(post.id, parentId, ErrorCode.NOT_FOUND);
            if (node.deleted) read(post.id, parentId, viewer);
            parent = node.id;
        }
        long total = jdbc.queryForObject(VISIBLE + "SELECT COUNT(*) FROM visible WHERE parent_comment_id <=> ?",
            Long.class, post.id, parent);
        List<Comment> rows = jdbc.query(VISIBLE + ROWS + """
            WHERE c.parent_comment_id <=> ? ORDER BY c.created_at,c.id LIMIT ? OFFSET ?
            """, (rs,i) -> map(rs,viewer), post.id, viewer == null ? null : viewer.getMemberId(), parent, size, (long)page * size);
        long pages = (total + size - 1) / size;
        return new Page(rows,page,size,total,pages,(long)page + 1 < pages);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Comment update(String id, String content, AuthorResult author) {
        validateContent(content);
        Post post = containingPost(id, true);
        Node target = owned(post, id, author);
        long replies = jdbc.queryForObject(VISIBLE + "SELECT COUNT(*) FROM visible WHERE parent_comment_id=?",
            Long.class, post.id, target.id);
        if (replies > 0) throw new BusinessException(ErrorCode.COMMENT_HAS_REPLIES);
        jdbc.update("UPDATE post_comment SET content=?,updated_at=UTC_TIMESTAMP() WHERE id=?", content,target.id);
        return read(post.id,id,author);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void delete(String id, AuthorResult author) {
        Post post = containingPost(id,true);
        Node target = owned(post,id,author);
        jdbc.update("UPDATE post_comment SET deleted_at=UTC_TIMESTAMP() WHERE id=?", target.id);
    }

    private void validateContent(String content) {
        if (content == null || content.isBlank() || content.codePointCount(0,content.length()) > 2000)
            throw new BusinessException(ErrorCode.VALIDATION_ERROR);
    }

    private Node owned(Post post, String id, AuthorResult author) {
        Node target = node(post.id,id,ErrorCode.NOT_FOUND);
        if (target.deleted) throw new BusinessException(ErrorCode.NOT_FOUND);
        if (!target.owner.equals(author.getMemberId())) throw new BusinessException(ErrorCode.FORBIDDEN);
        return target;
    }

    private Node node(long post, String id, ErrorCode missing) {
        return jdbc.query("SELECT id,uuid,depth,author_uuid,deleted_at FROM post_comment WHERE post_id=? AND uuid=BINARY ?",
            (rs,i) -> new Node(rs.getLong(1),rs.getString(2),rs.getInt(3),rs.getString(4),rs.getTimestamp(5)!=null),
            post,id).stream().findFirst().orElseThrow(() -> new BusinessException(missing));
    }

    private Post containingPost(String id, boolean lock) {
        var posts = jdbc.queryForList("SELECT p.uuid FROM post p JOIN post_comment c ON c.post_id=p.id WHERE c.uuid=BINARY ?",
            String.class,id);
        return post(posts.stream().findFirst().orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND)),lock);
    }

    // All mutations lock the post first, including concurrent post deletion.
    private Post post(String id, boolean lock) {
        String sql = "SELECT id,uuid,author_uuid FROM post WHERE uuid=BINARY ? AND deleted_at IS NULL";
        return jdbc.query(sql + (lock ? " FOR UPDATE" : ""),
            (rs,i) -> new Post(rs.getLong(1),rs.getString(2),rs.getString(3)),id)
            .stream().findFirst().orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private Comment read(long post, String id, AuthorResult viewer) {
        return jdbc.query(VISIBLE + ROWS + " WHERE c.uuid=BINARY ?", (rs,i) -> map(rs,viewer),
            post,viewer == null ? null : viewer.getMemberId(),id).stream().findFirst()
            .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private Comment map(ResultSet rs, AuthorResult viewer) throws SQLException {
        boolean deleted = rs.getTimestamp("deleted_at") != null;
        JsonNode author = null;
        if (!deleted) {
            String snapshot = rs.getString("author_profile");
            author = snapshot == null ? json.valueToTree(AuthorResult.of(rs.getString("author_uuid"),null,null))
                : json.readTree(snapshot);
        }
        LocalDateTime updated = rs.getObject("updated_at",LocalDateTime.class);
        return new Comment(rs.getString("uuid"),rs.getString("post_uuid"),rs.getString("parent_uuid"),
            rs.getInt("depth"),author,deleted ? null : rs.getString("content"),deleted,rs.getLong("likes"),
            rs.getLong("replies"),viewer == null ? null : rs.getBoolean("liked"),
            rs.getObject("created_at",LocalDateTime.class).atOffset(ZoneOffset.UTC),
            updated == null ? null : updated.atOffset(ZoneOffset.UTC));
    }
}
