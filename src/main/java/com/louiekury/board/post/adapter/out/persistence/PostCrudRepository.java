package com.louiekury.board.post.adapter.out.persistence;

import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import com.louiekury.board.post.application.port.out.ReadPostPort;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Repository
@RequiredArgsConstructor
public class PostCrudRepository implements ReadPostPort {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    private static final String FROM = """
        FROM post p JOIN board b ON p.board_id=b.id JOIN category c ON p.category_id=c.id
        WHERE p.deleted_at IS NULL
        """;
    private static final String SELECT = """
        SELECT p.uuid, b.uuid board_uuid, c.uuid category_uuid, c.name, p.title,
               p.author_uuid, p.author_profile, p.created_at, p.updated_at,
               (SELECT COUNT(*) FROM post_like l WHERE l.post_id=p.id) likes,
               (SELECT COUNT(*) FROM post_comment cm WHERE cm.post_id=p.id AND cm.deleted_at IS NULL) comments,
               EXISTS(SELECT 1 FROM post_like l WHERE l.post_id=p.id AND l.actor_uuid=?) liked
        """;

    @Transactional(readOnly = true)
    public Map<String,Object> list(String board, String category, int page, int size, AuthorResult viewer) {
        if (!exists("SELECT COUNT(*) FROM board WHERE uuid=BINARY ?", board)
                || category != null && !exists("SELECT COUNT(*) FROM category WHERE uuid=BINARY ?", category)) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        String filter = FROM + " AND b.uuid=BINARY ?";
        List<Object> params = new ArrayList<>(List.of(board));
        if (category != null) {
            filter += " AND c.uuid=BINARY ?";
            params.add(category);
        }
        long total = jdbc.queryForObject("SELECT COUNT(*) " + filter, Long.class, params.toArray());
        params.add(0, viewer == null ? null : viewer.getMemberId());
        params.add(size);
        params.add((long) page * size);
        var rows = jdbc.query(SELECT + filter + " ORDER BY p.created_at DESC,p.id DESC LIMIT ? OFFSET ?",
            (rs, i) -> map(rs, viewer, false), params.toArray());
        long pages = (total + size - 1) / size;
        return Map.of("content", rows, "page", page, "size", size, "totalElements", total,
            "totalPages", pages, "hasNext", (long)page + 1 < pages);
    }

    private boolean exists(String sql, String id) {
        return jdbc.queryForObject(sql, Long.class, id) > 0;
    }

    public Map<String,Object> detail(String id, AuthorResult viewer) {
        return jdbc.query(SELECT + ", p.content " + FROM + " AND p.uuid=BINARY ?", (rs,i) -> map(rs, viewer, true),
            viewer == null ? null : viewer.getMemberId(), id).stream().findFirst()
            .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private Map<String,Object> map(ResultSet rs, AuthorResult viewer, boolean detail) throws SQLException {
        var result = new LinkedHashMap<String,Object>();
        result.put("postId", rs.getString("uuid"));
        result.put("boardId", rs.getString("board_uuid"));
        result.put("category", Map.of("categoryId", rs.getString("category_uuid"), "name", rs.getString("name")));
        result.put("title", rs.getString("title"));
        String profile = rs.getString("author_profile");
        result.put("author", profile == null ? AuthorResult.of(rs.getString("author_uuid"), null, null) : json.readTree(profile));
        result.put("likeCount", rs.getLong("likes"));
        result.put("viewCount", 1);
        result.put("commentCount", rs.getLong("comments"));
        result.put("likedByMe", viewer == null ? null : rs.getBoolean("liked"));
        result.put("createdAt", rs.getObject("created_at", LocalDateTime.class).atOffset(ZoneOffset.UTC));
        var updated = rs.getObject("updated_at", LocalDateTime.class);
        result.put("updatedAt", updated == null ? null : updated.atOffset(ZoneOffset.UTC));
        if (detail) {
            result.put("content", rs.getString("content"));
            result.put("media", List.of());
        }
        return result;
    }
}
