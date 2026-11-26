package com.louiekury.board.board;

import com.louiekury.board.board.application.createboard.BoardConflictException;
import com.louiekury.board.board.application.createboard.CreateBoardUseCase;
import com.louiekury.board.board.application.manageboard.BoardInUseException;
import com.louiekury.board.board.application.manageboard.BoardNotFoundException;
import com.louiekury.board.board.application.updateboard.UpdateBoardUseCase;
import com.louiekury.board.board.application.deleteboard.DeleteBoardUseCase;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "BOARD_TEST_MYSQL_URL", matches = ".+")
class ManageBoardIntegrationTest {
    @Autowired private CreateBoardUseCase create;
    @Autowired private UpdateBoardUseCase updateBoard;
    @Autowired private DeleteBoardUseCase deleteBoard;
    @Autowired private JdbcClient jdbc;

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", () -> System.getenv("BOARD_TEST_MYSQL_URL"));
        properties.add("spring.datasource.username", () -> System.getenv("BOARD_TEST_MYSQL_USER"));
        properties.add("spring.datasource.password", () -> System.getenv().getOrDefault("BOARD_TEST_MYSQL_PASSWORD", ""));
        properties.add("spring.jpa.hibernate.ddl-auto", () -> "none");
    }

    @Test
    @DisplayName("이름 중복과 게시글 참조를 보호하고 빈 게시판만 삭제한다")
    void respectsDatabaseConstraints() {
        String prefix = UUID.randomUUID().toString();
        UUID board = create.createBoard(prefix).getBoardId();
        UUID other = create.createBoard(prefix + "-other").getBoardId();
        try {
            updateBoard.updateBoard(board, prefix + "-new");
            assertThrows(BoardConflictException.class, () -> updateBoard.updateBoard(board, prefix + "-other"));
            assertEquals(prefix + "-new", jdbc.sql("SELECT name FROM board WHERE uuid=?")
                .param(board.toString()).query(String.class).single());
            jdbc.sql("INSERT INTO category(uuid,name) VALUES (?,?)").params(prefix, prefix).update();
            jdbc.sql("""
                INSERT INTO post(uuid,board_id,category_id,author_uuid,title,content,created_at)
                SELECT ?, b.id, c.id, ?, '제목', '내용', NOW() FROM board b, category c
                WHERE b.uuid=? AND c.uuid=?
                """).params(prefix, prefix, board.toString(), prefix).update();
            assertThrows(BoardInUseException.class, () -> deleteBoard.deleteBoard(board));
            assertEquals(1, jdbc.sql("SELECT COUNT(*) FROM post WHERE uuid=?")
                .param(prefix).query(Integer.class).single());
            deleteBoard.deleteBoard(other);
            assertThrows(BoardNotFoundException.class, () -> deleteBoard.deleteBoard(other));
            assertThrows(BoardNotFoundException.class, () -> updateBoard.updateBoard(other, prefix));
        } finally {
            jdbc.sql("DELETE FROM post WHERE uuid=?").param(prefix).update();
            jdbc.sql("DELETE FROM category WHERE uuid=?").param(prefix).update();
            jdbc.sql("DELETE FROM board WHERE uuid IN (?,?)").params(board.toString(), other.toString()).update();
        }
    }
}
