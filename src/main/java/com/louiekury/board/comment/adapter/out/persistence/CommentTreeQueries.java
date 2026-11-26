package com.louiekury.board.comment.adapter.out.persistence;

import com.louiekury.board.comment.application.model.CommentResult;
import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.global.persistence.AuthorProfileSnapshot;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

@Repository
@RequiredArgsConstructor
class CommentTreeQueries {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    // 남아 있는 댓글에서 부모를 거슬러 올라간다. 삭제된 댓글도 표시할 자손이 있으면 트리에 남는다.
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

    long count(long post, Long parent) {
        // MySQL의 <=>는 양쪽이 NULL이어도 참이므로 parent가 없을 때 최상위 댓글만 센다.
        return jdbc.queryForObject(VISIBLE + "SELECT COUNT(*) FROM visible WHERE parent_comment_id <=> ?",
            Long.class, post, parent);
    }

    List<CommentResult> rows(long post, Long parent, int page, int size, AuthorResult viewer) {
        return jdbc.query(VISIBLE + ROWS + """
            WHERE c.parent_comment_id <=> ? ORDER BY c.created_at,c.id LIMIT ? OFFSET ?
            """, (rs, i) -> map(rs, viewer), post, viewer == null ? null : viewer.getMemberId(), parent, size, (long) page * size);
    }

    CommentResult read(long post, String id, AuthorResult viewer) {
        return jdbc.query(VISIBLE + ROWS + " WHERE c.uuid=BINARY ?", (rs, i) -> map(rs, viewer),
            post, viewer == null ? null : viewer.getMemberId(), id).stream().findFirst()
            .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private CommentResult map(ResultSet rs, AuthorResult viewer) throws SQLException {
        boolean deleted = rs.getTimestamp("deleted_at") != null;
        AuthorResult author = null;
        if (!deleted) {
            String snapshot = rs.getString("author_profile");
            author = AuthorProfileSnapshot.read(json, snapshot, rs.getString("author_uuid"));
        }
        LocalDateTime updated = rs.getObject("updated_at", LocalDateTime.class);
        return CommentResult.of(rs.getString("uuid"), rs.getString("post_uuid"), rs.getString("parent_uuid"),
            rs.getInt("depth"), author, deleted ? null : rs.getString("content"), deleted, rs.getLong("likes"),
            rs.getLong("replies"), viewer == null ? null : rs.getBoolean("liked"),
            rs.getObject("created_at", LocalDateTime.class).atOffset(ZoneOffset.UTC),
            updated == null ? null : updated.atOffset(ZoneOffset.UTC));
    }

}
