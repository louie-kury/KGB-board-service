package com.louiekury.board.post.adapter.out.mysql.repository;

import com.louiekury.board.post.application.port.in.dto.PostDetailResultDto;
import com.louiekury.board.post.domain.exception.PostNotFoundException;
import com.louiekury.board.post.domain.exception.PostTargetNotFoundException;
import com.louiekury.board.post.domain.model.PostDomain;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PostReadRepository {

    private static final String FIELDS = """
            SELECT p.uuid AS post_uuid, b.uuid AS board_uuid, c.uuid AS category_uuid, c.name AS category_name,
                   p.author_uuid,
                   COALESCE((SELECT u.nickname FROM user_info u
                             WHERE u.user_uuid = p.author_uuid
                             ORDER BY u.id DESC LIMIT 1), '알 수 없는 사용자') AS nickname,
                   p.title, p.created_at, p.updated_at,
            """;

    private static final String JOINS = """
             FROM post p JOIN board b ON b.id = p.board_id JOIN category c ON c.id = p.category_id
            """;

    private static final String BOARD_FILTER = """
             WHERE p.deleted_at IS NULL AND p.board_id = :board
               AND (:category IS NULL OR p.category_id = :category)
            """;

    private final JdbcClient jdbc;

    public PostReadRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Page<PostDetailResultDto> findPosts(String boardUuid, String categoryUuid, Pageable page) {
        long boardId = jdbc.sql("SELECT id FROM board WHERE uuid = :uuid").param("uuid", boardUuid)
                .query(Long.class).optional().orElseThrow(PostTargetNotFoundException::new);
        Long categoryId = categoryUuid == null ? null : jdbc.sql("SELECT id FROM category WHERE uuid = :uuid")
                .param("uuid", categoryUuid).query(Long.class).optional().orElseThrow(PostTargetNotFoundException::new);
        long total = jdbc.sql("SELECT COUNT(*) FROM post p " + BOARD_FILTER)
                .param("board", boardId).param("category", categoryId, Types.BIGINT).query(Long.class).single();
        if (page.getOffset() >= total) {
            return new PageImpl<>(List.of(), page, total);
        }

        var posts = jdbc.sql(FIELDS + "NULL AS content " + JOINS + BOARD_FILTER
                        + " ORDER BY p.created_at DESC, p.id DESC LIMIT :size OFFSET :offset")
                .param("board", boardId).param("category", categoryId, Types.BIGINT)
                .param("size", page.getPageSize()).param("offset", page.getOffset())
                .query(this::toResult).list();
        return new PageImpl<>(posts, page, total);
    }

    public PostDetailResultDto findDetail(String postUuid) {
        return jdbc.sql(FIELDS + "p.content " + JOINS + " WHERE p.uuid = :uuid AND p.deleted_at IS NULL")
                .param("uuid", postUuid)
                .query(this::toResult).optional().orElseThrow(PostNotFoundException::new);
    }

    private PostDetailResultDto toResult(ResultSet row, int index) throws SQLException {
        return PostDetailResultDto.builder()
                .postId(row.getString("post_uuid")).boardId(row.getString("board_uuid"))
                .categoryId(row.getString("category_uuid")).categoryName(row.getString("category_name"))
                .authorUuid(row.getString("author_uuid")).nickname(row.getString("nickname"))
                .title(row.getString("title")).content(row.getString("content"))
                .createdAt(timestamp(row, "created_at")).updatedAt(timestamp(row, "updated_at"))
                .build();
    }

    private OffsetDateTime timestamp(ResultSet row, String column) throws SQLException {
        LocalDateTime value = row.getObject(column, LocalDateTime.class);
        return value == null ? null : value.atZone(PostDomain.TIME_ZONE).toOffsetDateTime();
    }
}
