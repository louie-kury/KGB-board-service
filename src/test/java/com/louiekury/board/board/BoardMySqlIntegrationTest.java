package com.louiekury.board.board;

import com.jayway.jsonpath.JsonPath;
import com.louiekury.board.board.adapter.out.mysql.entity.BoardEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.CategoryEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.PostEntity;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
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
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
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
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    private final String boardName = "board-test-" + UUID.randomUUID();

    @Test
    @DisplayName("게시판 목록은 MySQL의 등록 순서대로 공개 UUID와 이름만 반환한다")
    void listsStoredBoards() throws Exception {
        insertTestBoard();
        entityManager.persist(new BoardEntity(UUID.randomUUID().toString(), "게시판-" + boardName));
        List<Map<String, Object>> expectedBoards = entityManager
                .createQuery("select b from BoardEntity b order by b.id", BoardEntity.class)
                .getResultList().stream().map(boardEntity -> Map.<String, Object>of(
                        "boardUuid", boardEntity.getUuid(), "name", boardEntity.getName())).toList();

        MockHttpServletResponse mockHttpServletResponse = mockMvc.perform(get("/api/boards"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value(200))
            .andReturn().getResponse();
        List<Map<String, Object>> boards = JsonPath.read(mockHttpServletResponse.getContentAsString(StandardCharsets.UTF_8), "$.data");
        assertThat(boards).containsExactlyElementsOf(expectedBoards);
    }

    @Test
    @DisplayName("100자 이름으로 생성한 게시판을 응답 UUID로 수정하고 삭제한다")
    void managesBoardUsingReturnedUuid() throws Exception {
        String initialName = boardName + "가".repeat(100 - boardName.length());
        MvcResult mvcResult = mockMvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + initialName + "\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.name").value(initialName))
            .andReturn();
        String boardUuid = JsonPath.read(mvcResult.getResponse().getContentAsString(), "$.data.boardUuid");
        mockMvc.perform(patch("/api/boards/{boardUuid}", boardUuid).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + boardName + "\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.boardUuid").value(boardUuid))
            .andExpect(jsonPath("$.data.name").value(boardName));
        assertThat(findBoardName(boardUuid)).isEqualTo(boardName);
        mockMvc.perform(delete("/api/boards/{boardUuid}", boardUuid)).andExpect(status().isNoContent());
        assertThat(entityManager.createQuery("select count(b) from BoardEntity b where b.uuid = :uuid", Long.class)
                .setParameter("uuid", boardUuid).getSingleResult()).isZero();
    }

    @Test
    @DisplayName("이미 존재하는 이름으로 생성하면 409를 반환하고 기존 게시판을 보존한다")
    void rejectsDuplicateCreate() throws Exception {
        String boardUuid = insertTestBoard();
        mockMvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + boardName + "\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
        assertThat(findBoardUuid(boardName)).isEqualTo(boardUuid);
    }

    @Test
    @DisplayName("수정할 이름이 101자면 400을 반환하고 저장된 이름을 보존한다")
    void rejectsOversizedUpdate() throws Exception {
        String boardUuid = insertTestBoard();
        mockMvc.perform(patch("/api/boards/{boardUuid}", boardUuid).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + "가".repeat(101) + "\"}"))
            .andExpect(status().isBadRequest());
        assertThat(findBoardName(boardUuid)).isEqualTo(boardName);
    }

    @Test
    @DisplayName("게시판 생성 응답의 공개 ID가 MySQL에 저장한 행의 UUID와 일치한다")
    void createsBoardInMySql() throws Exception {
        assertThat(entityManager.createQuery("select cast(function('database') as String)", String.class)
                .getSingleResult()).isEqualTo("svc_community");
        ResultActions resultActions = mockMvc.perform(post("/api/boards")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + boardName + "\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.name").value(boardName));

        String boardUuid = findBoardUuid(boardName);
        assertThat(UUID.fromString(boardUuid).toString()).isEqualTo(boardUuid);
        resultActions.andExpect(jsonPath("$.data.boardUuid").value(boardUuid));
    }

    @Test
    @DisplayName("공개 UUID로 게시판을 삭제하고 같은 요청을 반복하면 404를 반환한다")
    void deletesBoardByUuid() throws Exception {
        String boardUuid = insertTestBoard();

        mockMvc.perform(delete("/api/boards/{boardUuid}", boardUuid))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));
        assertThat(entityManager.createQuery("select count(b) from BoardEntity b where b.uuid = :uuid", Long.class)
                .setParameter("uuid", boardUuid).getSingleResult()).isZero();

        mockMvc.perform(delete("/api/boards/{boardUuid}", boardUuid))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("게시글이 참조하는 게시판은 409를 반환하고 게시판과 글을 보존한다")
    void keepsBoardWithPosts() throws Exception {
        String boardUuid = insertTestBoard();
        String postUuid = UUID.randomUUID().toString();
        String categoryUuid = UUID.randomUUID().toString();
        entityManager.persist(new CategoryEntity(categoryUuid, categoryUuid));
        entityManager.persist(new PostEntity(postUuid, boardUuid, categoryUuid, UUID.randomUUID().toString(),
                "test", "test", LocalDateTime.now(), null));

        mockMvc.perform(delete("/api/boards/{boardUuid}", boardUuid))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
        assertThat(entityManager.createQuery("""
            select count(p) from PostEntity p join BoardEntity b on p.boardUuid = b.uuid
            where b.uuid = :boardUuid and p.uuid = :postUuid
            """, Long.class).setParameter("boardUuid", boardUuid).setParameter("postUuid", postUuid).getSingleResult()).isOne();
    }

    @Test
    @DisplayName("게시판 이름을 수정한 뒤 같은 요청을 반복해도 UUID와 이름을 유지한다")
    void renamesBoard() throws Exception {
        String boardUuid = insertTestBoard();
        String updatedName = boardName + "-updated";
        for (int attempt = 0; attempt < 2; attempt++) {
            mockMvc.perform(patch("/api/boards/{boardUuid}", boardUuid).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"" + updatedName + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.boardUuid").value(boardUuid))
                .andExpect(jsonPath("$.data.name").value(updatedName));
        }
        assertThat(findBoardName(boardUuid))
            .isEqualTo(updatedName);
    }

    @Test
    @DisplayName("없는 게시판의 이름 수정은 404를 반환한다")
    void rejectsUpdateForMissingBoard() throws Exception {
        mockMvc.perform(patch("/api/boards/{boardUuid}", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"수정\"}"))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("다른 게시판과 이름이 겹치면 409를 반환하고 기존 이름을 보존한다")
    void rejectsDuplicateBoardName() throws Exception {
        String boardUuid = insertTestBoard();
        String existingName = boardName + "-taken";
        entityManager.persist(new BoardEntity(UUID.randomUUID().toString(), existingName));
        mockMvc.perform(patch("/api/boards/{boardUuid}", boardUuid).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + existingName + "\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
        entityManager.clear();
        assertThat(findBoardName(boardUuid)).isEqualTo(boardName);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"name\":null}", "{\"name\":\" \"}"})
    @DisplayName("수정할 이름이 누락되거나 비어 있으면 400을 반환한다")
    void rejectsEmptyBoardUpdate(String requestBody) throws Exception {
        mockMvc.perform(patch("/api/boards/{boardUuid}", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content(requestBody))
            .andExpect(status().isBadRequest());
    }

    private String findBoardName(String boardUuid) {
        return entityManager.createQuery("select b.name from BoardEntity b where b.uuid = :uuid", String.class)
                .setParameter("uuid", boardUuid).getSingleResult();
    }

    private String findBoardUuid(String name) {
        return entityManager.createQuery("select b.uuid from BoardEntity b where b.name = :name", String.class)
                .setParameter("name", name).getSingleResult();
    }

    private String insertTestBoard() {
        String boardUuid = UUID.randomUUID().toString();
        entityManager.persist(new BoardEntity(boardUuid, boardName));
        return boardUuid;
    }

    @AfterTransaction
    void verifiesTestRowWasRolledBack() {
        assertThat(entityManager.createQuery("select count(b) from BoardEntity b where b.name = :name", Long.class)
                .setParameter("name", boardName).getSingleResult()).isZero();
    }
}
