package com.louiekury.board.board;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
@Transactional
class BoardMySqlIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private final String name = "board-test-" + UUID.randomUUID();

    @Test
    @DisplayName("게시판 목록은 MySQL의 등록 순서대로 공개 UUID와 이름만 반환한다")
    void listsStoredBoards() throws Exception {
        insertTestBoard();
        jdbc.update("INSERT INTO board (uuid, name) VALUES (?, ?)", UUID.randomUUID().toString(), "게시판-" + name);
        var expected = jdbc.queryForList("SELECT uuid AS boardUuid, name FROM board ORDER BY id");

        var response = mvc.perform(get("/api/boards"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value(200))
            .andReturn().getResponse();
        List<Map<String, Object>> boards = JsonPath.read(response.getContentAsString(StandardCharsets.UTF_8), "$.data");
        assertThat(boards).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("100자 이름으로 생성한 게시판을 응답 UUID로 수정하고 삭제한다")
    void managesBoardUsingReturnedUuid() throws Exception {
        String initialName = name + "가".repeat(100 - name.length());
        var created = mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + initialName + "\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.name").value(initialName))
            .andReturn();
        String uuid = JsonPath.read(created.getResponse().getContentAsString(), "$.data.boardUuid");
        mvc.perform(patch("/api/boards/{boardUuid}", uuid).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.boardUuid").value(uuid))
            .andExpect(jsonPath("$.data.name").value(name));
        assertThat(jdbc.queryForObject("SELECT name FROM board WHERE uuid = ?", String.class, uuid)).isEqualTo(name);
        mvc.perform(delete("/api/boards/{boardUuid}", uuid)).andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM board WHERE uuid = ?", Long.class, uuid)).isZero();
    }

    @Test
    @DisplayName("이미 존재하는 이름으로 생성하면 409를 반환하고 기존 게시판을 보존한다")
    void rejectsDuplicateCreate() throws Exception {
        String uuid = insertTestBoard();
        mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
        assertThat(jdbc.queryForObject("SELECT uuid FROM board WHERE name = ?", String.class, name)).isEqualTo(uuid);
    }

    @Test
    @DisplayName("수정할 이름이 101자면 400을 반환하고 저장된 이름을 보존한다")
    void rejectsOversizedUpdate() throws Exception {
        String uuid = insertTestBoard();
        mvc.perform(patch("/api/boards/{boardUuid}", uuid).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + "가".repeat(101) + "\"}"))
            .andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("SELECT name FROM board WHERE uuid = ?", String.class, uuid)).isEqualTo(name);
    }

    @Test
    @DisplayName("게시판 생성 응답의 공개 ID가 MySQL에 저장한 행의 UUID와 일치한다")
    void createsBoardInMySql() throws Exception {
        assertThat(jdbc.queryForObject("SELECT DATABASE()", String.class)).isEqualTo("svc_community");
        var response = mvc.perform(post("/api/boards")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.name").value(name));

        String uuid = jdbc.queryForObject("SELECT uuid FROM board WHERE name = ?", String.class, name);
        assertThat(UUID.fromString(uuid).toString()).isEqualTo(uuid);
        response.andExpect(jsonPath("$.data.boardUuid").value(uuid));
    }

    @Test
    @DisplayName("공개 UUID로 게시판을 삭제하고 같은 요청을 반복하면 404를 반환한다")
    void deletesBoardByUuid() throws Exception {
        String uuid = insertTestBoard();

        mvc.perform(delete("/api/boards/{boardUuid}", uuid))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM board WHERE uuid = ?", Long.class, uuid)).isZero();

        mvc.perform(delete("/api/boards/{boardUuid}", uuid))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("게시글이 참조하는 게시판은 409를 반환하고 게시판과 글을 보존한다")
    void keepsBoardWithPosts() throws Exception {
        String uuid = insertTestBoard();
        String category = UUID.randomUUID().toString();
        String post = UUID.randomUUID().toString();
        jdbc.update("INSERT INTO category (uuid, name) VALUES (?, ?)", category, name);
        jdbc.update("""
            INSERT INTO post (uuid, board_uuid, category_uuid, author_uuid, title, content, created_at)
            SELECT ?, b.uuid, c.uuid, ?, 'test', 'test', NOW()
            FROM board b CROSS JOIN category c WHERE b.uuid = ? AND c.uuid = ?
            """, post, UUID.randomUUID().toString(), uuid, category);

        mvc.perform(delete("/api/boards/{boardUuid}", uuid))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
        assertThat(jdbc.queryForObject("""
            SELECT COUNT(*) FROM post p JOIN board b ON p.board_uuid = b.uuid
            WHERE b.uuid = ? AND p.uuid = ?
            """, Long.class, uuid, post)).isOne();
    }

    @Test
    @DisplayName("게시판 이름을 수정한 뒤 같은 요청을 반복해도 UUID와 이름을 유지한다")
    void renamesBoard() throws Exception {
        String uuid = insertTestBoard();
        String updated = name + "-updated";
        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(patch("/api/boards/{boardUuid}", uuid).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"" + updated + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.boardUuid").value(uuid))
                .andExpect(jsonPath("$.data.name").value(updated));
        }
        assertThat(jdbc.queryForObject("SELECT name FROM board WHERE uuid = ?", String.class, uuid))
            .isEqualTo(updated);
    }

    @Test
    @DisplayName("없는 게시판의 이름 수정은 404를 반환한다")
    void rejectsUpdateForMissingBoard() throws Exception {
        mvc.perform(patch("/api/boards/{boardUuid}", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"수정\"}"))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("다른 게시판과 이름이 겹치면 409를 반환하고 기존 이름을 보존한다")
    void rejectsDuplicateBoardName() throws Exception {
        String uuid = insertTestBoard();
        String taken = name + "-taken";
        jdbc.update("INSERT INTO board (uuid, name) VALUES (?, ?)", UUID.randomUUID().toString(), taken);
        mvc.perform(patch("/api/boards/{boardUuid}", uuid).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + taken + "\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
        assertThat(jdbc.queryForObject("SELECT name FROM board WHERE uuid = ?", String.class, uuid)).isEqualTo(name);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"name\":null}", "{\"name\":\" \"}"})
    @DisplayName("수정할 이름이 누락되거나 비어 있으면 400을 반환한다")
    void rejectsEmptyBoardUpdate(String body) throws Exception {
        mvc.perform(patch("/api/boards/{boardUuid}", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isBadRequest());
    }

    private String insertTestBoard() {
        String uuid = UUID.randomUUID().toString();
        jdbc.update("INSERT INTO board (uuid, name) VALUES (?, ?)", uuid, name);
        return uuid;
    }

    @AfterTransaction
    void verifiesTestRowWasRolledBack() {
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM board WHERE name = ?", Long.class, name)).isZero();
    }
}
