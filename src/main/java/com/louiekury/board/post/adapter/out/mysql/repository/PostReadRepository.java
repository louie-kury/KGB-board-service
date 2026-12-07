package com.louiekury.board.post.adapter.out.mysql.repository;

import com.louiekury.board.post.application.port.in.dto.PostDetailResultDto;
import com.louiekury.board.post.domain.exception.PostNotFoundException;
import com.louiekury.board.post.domain.exception.PostTargetNotFoundException;
import com.louiekury.board.post.domain.model.PostDomain;
import java.sql.ResultSet;
import java.sql.SQLException;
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
            SELECT p.uuid AS post_uuid, p.board_uuid, p.author_uuid,
                   c.uuid AS category_uuid, c.name AS category_name,
                   COALESCE(n.nickname, '알 수 없는 사용자') AS nickname,
                   p.title, p.created_at, p.updated_at,
            """;

    private static final String JOINS = """
             FROM post p
             LEFT JOIN category c ON c.uuid = p.category_uuid
             LEFT JOIN member_nickname n ON n.member_uuid = p.author_uuid
            """;

    private static final String BOARD_FILTER = """
             WHERE p.deleted_at IS NULL AND p.board_uuid = :board
            """;

    private final JdbcClient jdbc;

    public PostReadRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Page<PostDetailResultDto> findPosts(String boardUuid, Pageable page, boolean sortByLikes) {
        jdbc.sql("SELECT 1 FROM board WHERE uuid = :uuid").param("uuid", boardUuid)
                .query(Integer.class).optional().orElseThrow(PostTargetNotFoundException::new);
        long total = jdbc.sql("SELECT COUNT(*) FROM post p " + BOARD_FILTER)
                .param("board", boardUuid).query(Long.class).single();
        if (page.getOffset() >= total) {
            return new PageImpl<>(List.of(), page, total);
        }

        String likesOrder = sortByLikes ? "(SELECT COUNT(*) FROM post_like l WHERE l.post_uuid = p.uuid) DESC, " : "";
        var posts = jdbc.sql(FIELDS + "NULL AS content " + JOINS + BOARD_FILTER
                        + " ORDER BY " + likesOrder + "p.created_at DESC, p.id DESC LIMIT :size OFFSET :offset")
                .param("board", boardUuid)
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
                .postUuid(row.getString("post_uuid")).boardUuid(row.getString("board_uuid"))
                .categoryUuid(row.getString("category_uuid")).categoryName(row.getString("category_name"))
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
