package com.louiekury.board.post;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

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
class PostMySqlIntegrationTest {

    private static final String AUTHOR_UUID = UUID.randomUUID().toString();
    private static final String OTHER_AUTHOR_UUID = UUID.randomUUID().toString();

    @Autowired private EntityManager entityManager;
    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ObjectMapper json;

    private final String boardUuid = UUID.randomUUID().toString();
    private final String title = "테스트-" + boardUuid;

    @BeforeEach
    void insertTargets() {
        jdbc.update("INSERT INTO member_nickname (member_uuid, nickname) VALUES (?, ?)", AUTHOR_UUID, "글쓴이");
        jdbc.update("INSERT INTO board (uuid, name) VALUES (?, ?)", boardUuid, "게시판-" + boardUuid);
    }

    @Test
    void createsPostWithHeaderAuthorAndBoardUuid() throws Exception {
        var response = create(AUTHOR_UUID.toUpperCase(Locale.ROOT), Map.of("boardUuid", boardUuid,
                "title", title, "content", "반갑습니다.", "authorUuid", UUID.randomUUID().toString()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$..id").isEmpty())
                .andExpect(jsonPath("$..postId").isEmpty())
                .andExpect(jsonPath("$.data.boardUuid").value(boardUuid))
                .andExpect(jsonPath("$.data.author.memberUuid").value(AUTHOR_UUID))
                .andExpect(jsonPath("$.data.author.nickname").value("글쓴이"))
                .andExpect(jsonPath("$.data.title").value(title))
                .andExpect(jsonPath("$.data.content").value("반갑습니다."))
                .andExpect(jsonPath("$.data.viewCount").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.likeCount").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.commentCount").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.likedByMe").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.media").isEmpty())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String uuid = UUID.fromString(JsonPath.read(response, "$.data.postUuid")).toString();
        String createdAt = JsonPath.read(response, "$.data.createdAt");
        var stored = jdbc.queryForObject("""
                SELECT p.created_at FROM post p JOIN board b ON b.uuid = p.board_uuid
                WHERE p.uuid = ? AND b.uuid = ? AND p.author_uuid = ?
                  AND p.title = ? AND p.content = ? AND p.updated_at IS NULL AND p.deleted_at IS NULL
                """, java.time.LocalDateTime.class, uuid, boardUuid, AUTHOR_UUID, title, "반갑습니다.");
        assertThat(stored).isEqualTo(OffsetDateTime.parse(createdAt).toLocalDateTime());
    }

    @Test
    void createsPostBeforeAuthorsNicknameIsAvailable() throws Exception {
        create(OTHER_AUTHOR_UUID, Map.of("boardUuid", boardUuid,
                "title", title, "content", "첫 게시글"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.author.memberUuid").value(OTHER_AUTHOR_UUID))
                .andExpect(jsonPath("$.data.author.nickname").value("알 수 없는 사용자"));
    }

    @Test
    void rejectsMissingBoard() throws Exception {
        create(AUTHOR_UUID, Map.of("boardUuid", UUID.randomUUID().toString(), "title", title, "content", "본문"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
        assertNoPost();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "invalid", "1-1-1-1-1"})
    void rejectsMissingOrInvalidAccountId(String accountId) throws Exception {
        create(accountId, Map.of("boardUuid", boardUuid, "title", title, "content", "본문"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
        assertNoPost();
    }

    @ParameterizedTest
    @ValueSource(strings = {"1", "1-1-1-1-1"})
    void rejectsNonUuidResourceIdentifiers(String invalid) throws Exception {
        mvc.perform(get("/api/posts/{postUuid}", invalid)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/posts").param("boardUuid", invalid)).andExpect(status().isBadRequest());
        edit(invalid, AUTHOR_UUID, Map.of("title", "수정")).andExpect(status().isBadRequest());
        mvc.perform(delete("/api/posts/{postUuid}", invalid).header("X-Account-Id", AUTHOR_UUID))
                .andExpect(status().isBadRequest());
        create(AUTHOR_UUID, Map.of("boardUuid", invalid, "title", title, "content", "본문"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requiresBoardUuidForListingAndCreatingPosts() throws Exception {
        mvc.perform(get("/api/posts").param("boardId", "42")).andExpect(status().isBadRequest());
        create(AUTHOR_UUID, Map.of("boardId", 42, "title", title, "content", "본문"))
                .andExpect(status().isBadRequest());
        create(AUTHOR_UUID, Map.of("boardUuid", 42, "title", title, "content", "본문"))
                .andExpect(status().isBadRequest());
        assertNoPost();
    }

    @Test
    void documentsBearerAuthenticationAndHidesTheGatewayAccountHeader() throws Exception {
        var docs = mvc.perform(get("/api/docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Board Service API"))
                .andExpect(jsonPath("$.info.version").value("v1"))
                .andExpect(jsonPath("$.servers[0].url").value("/"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"))
                .andExpect(jsonPath("$.security[0].bearerAuth").isArray());
        for (String operation : List.of("['/api/posts'].post", "['/api/posts/{postUuid}'].patch",
                "['/api/posts/{postUuid}'].delete")) {
            docs.andExpect(jsonPath("$.paths" + operation
                    + ".parameters[?(@.in == 'header' && @.name == 'X-Account-Id')]").doesNotExist());
        }
        docs.andExpect(jsonPath("$.paths['/api/posts'].get.parameters[?(@.in == 'header')]").isEmpty())
                .andExpect(jsonPath("$.components.schemas.PostDetailResponseVo.properties.postUuid").exists())
                .andExpect(jsonPath("$.paths['/api/posts'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/posts/{postUuid}'].delete.responses['204']").exists());
    }

    @Test
    void rejectsOversizedTitleAndUnsupportedAttachments() throws Exception {
        create(AUTHOR_UUID, Map.of("boardUuid", boardUuid,
                "title", "a".repeat(201), "content", "본문"))
                .andExpect(status().isBadRequest());
        create(AUTHOR_UUID, Map.of("boardUuid", boardUuid,
                "title", title, "content", "본문", "mediaIds", List.of("file")))
                .andExpect(status().isBadRequest());
        assertNoPost();
    }

    @Test
    void rejectsInvalidContent() throws Exception {
        for (String content : new String[]{" ", "한".repeat(21846)}) {
            create(AUTHOR_UUID, Map.of("boardUuid", boardUuid, "title", title, "content", content))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        }
        assertNoPost();
    }

    @Test
    void patchesOnlySuppliedFieldsAndReturnsCurrentDetails() throws Exception {
        String uuid = createTestPost();
        edit(uuid, AUTHOR_UUID, Map.of("title", "바뀐 제목"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data.postUuid").value(uuid))
                .andExpect(jsonPath("$.data.boardUuid").value(boardUuid))
                .andExpect(jsonPath("$.data.author.memberUuid").value(AUTHOR_UUID))
                .andExpect(jsonPath("$.data.title").value("바뀐 제목"))
                .andExpect(jsonPath("$.data.content").value("원래 본문"))
                .andExpect(jsonPath("$.data.likeCount").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.likedByMe").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.commentCount").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.viewCount").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.updatedAt").isString());
        entityManager.flush();
        entityManager.clear();
        edit(uuid, AUTHOR_UUID, Map.of("content", "바뀐 본문"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("바뀐 제목"))
                .andExpect(jsonPath("$.data.content").value("바뀐 본문"));
        entityManager.flush();
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM post WHERE uuid = ? AND title = ? AND content = ? AND updated_at IS NOT NULL
                """, Long.class, uuid, "바뀐 제목", "바뀐 본문")).isOne();
    }

    @Test
    void softDeletesPostAndRejectsLaterWrites() throws Exception {
        String uuid = createTestPost();
        mvc.perform(delete("/api/posts/{postUuid}", uuid).header("X-Account-Id", AUTHOR_UUID))
                .andExpect(status().isNoContent()).andExpect(content().string(""));
        entityManager.flush();
        entityManager.clear();
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM post WHERE uuid = ? AND deleted_at IS NOT NULL AND content = ?
                """, Long.class, uuid, "원래 본문")).isOne();
        edit(uuid, AUTHOR_UUID, Map.of("title", "수정")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/posts/{postUuid}", uuid).header("X-Account-Id", AUTHOR_UUID))
                .andExpect(status().isNotFound());
    }

    @Test
    void concealsMissingAndOtherAuthorsPostsAndRequiresAccountId() throws Exception {
        String uuid = createTestPost();
        for (String id : List.of(uuid, UUID.randomUUID().toString())) {
            edit(id, OTHER_AUTHOR_UUID, Map.of("title", "수정", "authorUuid", AUTHOR_UUID))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
            mvc.perform(delete("/api/posts/{postUuid}", id).header("X-Account-Id", OTHER_AUTHOR_UUID))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
        }
        mvc.perform(patch("/api/posts/{postUuid}", uuid).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"수정\"}")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/posts/{postUuid}", uuid)).andExpect(status().isUnauthorized());
        entityManager.flush();
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM post WHERE uuid = ? AND title = ? AND updated_at IS NULL AND deleted_at IS NULL
                """, Long.class, uuid, title)).isOne();
    }

    @Test
    void rejectsEmptyInvalidAndUnsupportedUpdatesWithoutChangingPost() throws Exception {
        String uuid = createTestPost();
        for (Map<String, ?> body : List.<Map<String, ?>>of(Map.of(), Map.of("title", " "),
                Map.of("title", "가".repeat(201)), Map.of("content", "한".repeat(21846)),
                Map.of("title", "수정", "mediaIds", List.of("file")))) {
            edit(uuid, AUTHOR_UUID, body).andExpect(status().isBadRequest());
        }
        mvc.perform(patch("/api/posts/{postUuid}", uuid).header("X-Account-Id", AUTHOR_UUID)
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":null,\"content\":\"수정\"}"))
                .andExpect(status().isBadRequest());
        entityManager.flush();
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM post WHERE uuid = ? AND title = ? AND content = ? AND updated_at IS NULL
                """, Long.class, uuid, title, "원래 본문")).isOne();
    }

    @Test
    void listsOnlyTheRequestedBoardWithStablePagesAndNoBody() throws Exception {
        String first = createTestPost();
        String second = createTestPost();
        String otherBoard = UUID.randomUUID().toString();
        jdbc.update("INSERT INTO board (uuid, name) VALUES (?, ?)", otherBoard, otherBoard);
        create(AUTHOR_UUID, Map.of("boardUuid", otherBoard, "title", title, "content", "다른 게시판의 글"))
                .andExpect(status().isCreated());
        jdbc.update("UPDATE post SET created_at = '2026-01-01 12:00:00' WHERE uuid IN (?, ?)", first, second);

        mvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].postUuid").value(second))
                .andExpect(jsonPath("$.data.content[0].author.nickname").value("글쓴이"))
                .andExpect(jsonPath("$.data.content[0].likedByMe").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.content[0].viewCount").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.content[0].content").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.content[0].media").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.page").value(0)).andExpect(jsonPath("$.data.size").value(1))
                .andExpect(jsonPath("$.data.totalElements").value(2)).andExpect(jsonPath("$.data.totalPages").value(2))
                .andExpect(jsonPath("$.data.hasNext").value(true));
        mvc.perform(get("/api/posts").param("boardUuid", boardUuid)
                        .param("page", "1").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].postUuid").value(first))
                .andExpect(jsonPath("$.data.hasNext").value(false));
        mvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("page", "3").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.totalElements").value(2));
    }

    @Test
    void ordersPopularPostsByLikesThenNewest() throws Exception {
        String mostLiked = createTestPost();
        String older = createTestPost();
        String newest = createTestPost();
        jdbc.update("UPDATE post SET created_at = '2026-01-01 12:00:00' WHERE board_uuid = ?", boardUuid);
        jdbc.update("INSERT INTO post_like (post_uuid, actor_uuid, actor_role, created_at) VALUES (?, ?, 'CAREGIVER', NOW())",
                mostLiked, AUTHOR_UUID);

        mvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("sort", "popular"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].postUuid").value(mostLiked))
                .andExpect(jsonPath("$.data.content[1].postUuid").value(newest))
                .andExpect(jsonPath("$.data.content[2].postUuid").value(older));
        mvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("sort", "unknown"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void readsPublicDetailWithoutLogin() throws Exception {
        String uuid = createTestPost();

        mvc.perform(get("/api/posts/{postUuid}", uuid))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.postUuid").value(uuid))
                .andExpect(jsonPath("$.data.content").value("원래 본문")).andExpect(jsonPath("$.data.media").isArray())
                .andExpect(jsonPath("$.data.author.nickname").value("글쓴이"))
                .andExpect(jsonPath("$.data.likeCount").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.likedByMe").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.viewCount").doesNotHaveJsonPath());
    }

    @Test
    void handlesEmptyBoardsMissingFiltersAndDeletedPosts() throws Exception {
        mvc.perform(get("/api/posts").param("boardUuid", boardUuid))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.totalPages").value(0)).andExpect(jsonPath("$.data.size").value(20));
        mvc.perform(get("/api/posts")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/posts").param("boardUuid", " ")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("page", "-1")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("size", "101")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("size", "x")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/posts").param("boardUuid", UUID.randomUUID().toString())).andExpect(status().isNotFound());
        String uuid = createTestPost();
        mvc.perform(delete("/api/posts/{postUuid}", uuid).header("X-Account-Id", AUTHOR_UUID))
                .andExpect(status().isNoContent());
        entityManager.flush();
        mvc.perform(get("/api/posts").param("boardUuid", boardUuid)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0));
        mvc.perform(get("/api/posts/{postUuid}", uuid)).andExpect(status().isNotFound());
        mvc.perform(get("/api/posts/{postUuid}", UUID.randomUUID().toString())).andExpect(status().isNotFound());
    }

    private String createTestPost() throws Exception {
        var response = create(AUTHOR_UUID, Map.of("boardUuid", boardUuid,
                "title", title, "content", "원래 본문")).andExpect(status().isCreated()).andReturn().getResponse();
        entityManager.clear();
        return JsonPath.read(response.getContentAsString(StandardCharsets.UTF_8), "$.data.postUuid");
    }

    private ResultActions edit(String uuid, String authorUuid, Map<String, ?> body) throws Exception {
        return mvc.perform(patch("/api/posts/{postUuid}", uuid).header("X-Account-Id", authorUuid)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    private ResultActions create(String accountId, Map<String, Object> body) throws Exception {
        var request = post("/api/posts").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        if (accountId != null) {
            request.header("X-Account-Id", accountId);
        }
        return mvc.perform(request);
    }

    @AfterTransaction
    void assertNoPost() {
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM post WHERE title = ?", Long.class, title)).isZero();
    }
}
