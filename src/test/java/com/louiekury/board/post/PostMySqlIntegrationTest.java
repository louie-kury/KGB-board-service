package com.louiekury.board.post;

import com.jayway.jsonpath.JsonPath;
import com.louiekury.board.board.adapter.out.mysql.entity.BoardEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.CategoryEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.MemberNicknameEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.PostEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.PostLikeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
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
    @Autowired private MockMvc mockMvc;
    @Autowired private TransactionTemplate transactionTemplate;
    @Autowired private ObjectMapper objectMapper;

    private final String boardUuid = UUID.randomUUID().toString();
    private final String categoryUuid = UUID.randomUUID().toString();
    private final String title = "테스트-" + boardUuid;

    @BeforeEach
    void insertTargets() {
        transactionTemplate.executeWithoutResult(status -> {
            entityManager.persist(new CategoryEntity(categoryUuid, categoryUuid));
            entityManager.persist(new MemberNicknameEntity(AUTHOR_UUID, "글쓴이"));
            entityManager.persist(new BoardEntity(boardUuid, "게시판-" + boardUuid));
        });
    }

    @Test
    void createsPostWithHeaderAuthorAndBoardUuid() throws Exception {
        String responseBody = create(AUTHOR_UUID.toUpperCase(Locale.ROOT), Map.of("boardUuid", boardUuid,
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
                .andExpect(jsonPath("$.data.likeCount").value(0))
                .andExpect(jsonPath("$.data.commentCount").value(0))
                .andExpect(jsonPath("$.data.likedByMe").value(false))
                .andExpect(jsonPath("$.data.category.categoryUuid").value(categoryUuid))
                .andExpect(jsonPath("$.data.category.name").value(categoryUuid))
                .andExpect(jsonPath("$.data.updatedAt").hasJsonPath())
                .andExpect(jsonPath("$.data.media").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.author.profileMedia").doesNotHaveJsonPath())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String postUuid = UUID.fromString(JsonPath.read(responseBody, "$.data.postUuid")).toString();
        String createdAt = JsonPath.read(responseBody, "$.data.createdAt");
        PostEntity postEntity = reloadPost(postUuid);
        assertThat(postEntity.getBoardUuid()).isEqualTo(boardUuid);
        assertThat(postEntity.getAuthorUuid()).isEqualTo(AUTHOR_UUID);
        assertThat(postEntity.getTitle()).isEqualTo(title);
        assertThat(postEntity.getContent()).isEqualTo("반갑습니다.");
        assertThat(postEntity.getUpdatedAt()).isNull();
        assertThat(postEntity.getDeletedAt()).isNull();
        assertThat(postEntity.getCreatedAt()).isEqualTo(OffsetDateTime.parse(createdAt).toLocalDateTime());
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
    void rejectsMissingOrInvalidAccountId(String accountUuid) throws Exception {
        create(accountUuid, Map.of("boardUuid", boardUuid, "title", title, "content", "본문"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
        assertNoPost();
    }

    @ParameterizedTest
    @ValueSource(strings = {"1", "1-1-1-1-1"})
    void rejectsNonUuidResourceIdentifiers(String invalidUuid) throws Exception {
        mockMvc.perform(get("/api/posts/{postUuid}", invalidUuid)).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/posts").param("boardUuid", invalidUuid)).andExpect(status().isBadRequest());
        edit(invalidUuid, AUTHOR_UUID, Map.of("title", "수정")).andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/posts/{postUuid}", invalidUuid).header("X-Account-Id", AUTHOR_UUID))
                .andExpect(status().isBadRequest());
        create(AUTHOR_UUID, Map.of("boardUuid", invalidUuid, "title", title, "content", "본문"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requiresBoardUuidForListingAndCreatingPosts() throws Exception {
        mockMvc.perform(get("/api/posts").param("boardId", "42")).andExpect(status().isBadRequest());
        create(AUTHOR_UUID, Map.of("boardId", 42, "title", title, "content", "본문"))
                .andExpect(status().isBadRequest());
        create(AUTHOR_UUID, Map.of("boardUuid", 42, "title", title, "content", "본문"))
                .andExpect(status().isBadRequest());
        assertNoPost();
    }

    @Test
    void documentsBearerAuthenticationAndHidesTheGatewayAccountHeader() throws Exception {
        ResultActions apiDocsResultActions = mockMvc.perform(get("/api/docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Board Service API"))
                .andExpect(jsonPath("$.info.version").value("v1"))
                .andExpect(jsonPath("$.servers[0].url").value("/"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"))
                .andExpect(jsonPath("$.security[0].bearerAuth").isArray());
        for (String operationPath : List.of("['/api/posts'].post", "['/api/posts/{postUuid}'].patch",
                "['/api/posts/{postUuid}'].delete")) {
            apiDocsResultActions.andExpect(jsonPath("$.paths" + operationPath
                    + ".parameters[?(@.in == 'header' && @.name == 'X-Account-Id')]").doesNotExist());
        }
        for (String path : List.of("/api/posts", "/api/posts/{postUuid}")) {
            apiDocsResultActions.andExpect(jsonPath("$.paths['" + path + "'].get.security[0].bearerAuth").isArray())
                    .andExpect(jsonPath("$.paths['" + path + "'].get.security[1]").isEmpty());
        }
        for (String responseSchema : List.of("GetPostSummaryResponseVo", "GetPostDetailResponseVo")) {
            for (String field : List.of("postUuid", "likeCount", "commentCount", "likedByMe")) {
                apiDocsResultActions.andExpect(jsonPath("$.components.schemas." + responseSchema + ".properties." + field).exists());
            }
        }
        for (String filter : List.of("categoryUuid", "authorUuid", "q", "sort", "page", "size")) {
            apiDocsResultActions.andExpect(jsonPath("$.paths['/api/posts'].get.parameters[?(@.name == '" + filter + "')]").isNotEmpty());
        }
        apiDocsResultActions.andExpect(jsonPath("$.paths['/api/posts'].get.parameters[?(@.in == 'header')]").isEmpty())
                .andExpect(jsonPath("$.components.schemas.PostDetailResponseVo.properties.postUuid").exists())
                .andExpect(jsonPath("$.paths['/api/posts'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/posts/{postUuid}'].delete.responses['204']").exists());
    }

    @Test
    void rejectsOversizedTitleAndUnknownCategory() throws Exception {
        create(AUTHOR_UUID, Map.of("boardUuid", boardUuid,
                "title", "a".repeat(201), "content", "본문"))
                .andExpect(status().isBadRequest());
        create(AUTHOR_UUID, Map.of("boardUuid", boardUuid,
                "title", title, "content", "본문", "categoryUuid", UUID.randomUUID().toString()))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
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
        String postUuid = createTestPost();
        edit(postUuid, AUTHOR_UUID, Map.of("title", "바뀐 제목"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data.postUuid").value(postUuid))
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
        edit(postUuid, AUTHOR_UUID, Map.of("content", "바뀐 본문"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("바뀐 제목"))
                .andExpect(jsonPath("$.data.content").value("바뀐 본문"));
        PostEntity postEntity = reloadPost(postUuid);
        assertThat(postEntity.getTitle()).isEqualTo("바뀐 제목");
        assertThat(postEntity.getContent()).isEqualTo("바뀐 본문");
        assertThat(postEntity.getUpdatedAt()).isNotNull();
    }

    @Test
    void softDeletesPostAndRejectsLaterWrites() throws Exception {
        String postUuid = createTestPost();
        mockMvc.perform(delete("/api/posts/{postUuid}", postUuid).header("X-Account-Id", AUTHOR_UUID))
                .andExpect(status().isNoContent()).andExpect(content().string(""));
        PostEntity postEntity = reloadPost(postUuid);
        assertThat(postEntity.getDeletedAt()).isNotNull();
        assertThat(postEntity.getContent()).isEqualTo("원래 본문");
        edit(postUuid, AUTHOR_UUID, Map.of("title", "수정")).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/posts/{postUuid}", postUuid).header("X-Account-Id", AUTHOR_UUID))
                .andExpect(status().isNotFound());
    }

    @Test
    void concealsMissingAndOtherAuthorsPostsAndRequiresAccountId() throws Exception {
        String postUuid = createTestPost();
        for (String targetPostUuid : List.of(postUuid, UUID.randomUUID().toString())) {
            edit(targetPostUuid, OTHER_AUTHOR_UUID, Map.of("title", "수정", "authorUuid", AUTHOR_UUID))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
            mockMvc.perform(delete("/api/posts/{postUuid}", targetPostUuid).header("X-Account-Id", OTHER_AUTHOR_UUID))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
        }
        mockMvc.perform(patch("/api/posts/{postUuid}", postUuid).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"수정\"}")).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/posts/{postUuid}", postUuid)).andExpect(status().isUnauthorized());
        PostEntity postEntity = reloadPost(postUuid);
        assertThat(postEntity.getTitle()).isEqualTo(title);
        assertThat(postEntity.getUpdatedAt()).isNull();
        assertThat(postEntity.getDeletedAt()).isNull();
    }

    @Test
    void rejectsEmptyInvalidAndUnsupportedUpdatesWithoutChangingPost() throws Exception {
        String postUuid = createTestPost();
        for (Map<String, ?> requestBody : List.<Map<String, ?>>of(Map.of(), Map.of("title", " "),
                Map.of("title", "가".repeat(201)), Map.of("content", "한".repeat(21846)))) {
            edit(postUuid, AUTHOR_UUID, requestBody).andExpect(status().isBadRequest());
        }
        mockMvc.perform(patch("/api/posts/{postUuid}", postUuid).header("X-Account-Id", AUTHOR_UUID)
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":null,\"content\":\"수정\"}"))
                .andExpect(status().isBadRequest());
        PostEntity postEntity = reloadPost(postUuid);
        assertThat(postEntity.getTitle()).isEqualTo(title);
        assertThat(postEntity.getContent()).isEqualTo("원래 본문");
        assertThat(postEntity.getUpdatedAt()).isNull();
    }

    @Test
    void listsOnlyTheRequestedBoardWithStablePagesAndNoBody() throws Exception {
        String firstPostUuid = createTestPost();
        String secondPostUuid = createTestPost();
        String otherBoardUuid = UUID.randomUUID().toString();
        entityManager.persist(new BoardEntity(otherBoardUuid, otherBoardUuid));
        create(AUTHOR_UUID, Map.of("boardUuid", otherBoardUuid, "title", title, "content", "다른 게시판의 글"))
                .andExpect(status().isCreated());
        setSameCreatedAt(List.of(firstPostUuid, secondPostUuid));

        mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].postUuid").value(secondPostUuid))
                .andExpect(jsonPath("$.data.content[0].author.nickname").value("글쓴이"))
                .andExpect(jsonPath("$.data.content[0].likedByMe").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.data.content[0].viewCount").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.content[0].content").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.content[0].media").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.page").value(0)).andExpect(jsonPath("$.data.size").value(1))
                .andExpect(jsonPath("$.data.totalElements").value(2)).andExpect(jsonPath("$.data.totalPages").value(2))
                .andExpect(jsonPath("$.data.hasNext").value(true));
        mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid)
                        .param("page", "1").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].postUuid").value(firstPostUuid))
                .andExpect(jsonPath("$.data.hasNext").value(false));
        mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("page", "3").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.totalElements").value(2));
    }

    @Test
    void ordersPopularPostsByLikesThenNewest() throws Exception {
        String mostLikedPostUuid = createTestPost();
        String olderPostUuid = createTestPost();
        String newestPostUuid = createTestPost();
        setSameCreatedAt(List.of(mostLikedPostUuid, olderPostUuid, newestPostUuid));
        entityManager.persist(new PostLikeEntity(mostLikedPostUuid, AUTHOR_UUID, "CAREGIVER", LocalDateTime.now()));

        mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("sort", "popular"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].postUuid").value(mostLikedPostUuid))
                .andExpect(jsonPath("$.data.content[1].postUuid").value(newestPostUuid))
                .andExpect(jsonPath("$.data.content[2].postUuid").value(olderPostUuid));
        mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("sort", "unknown"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void combinesCategoryAuthorAndLiteralContentOrNicknameSearchBeforeCountingPages() throws Exception {
        String matchingPostUuid = createTestPost();
        edit(matchingPostUuid, AUTHOR_UUID, Map.of("content", "특가 10%_할인")).andExpect(status().isOk());
        String otherCategoryUuid = UUID.randomUUID().toString();
        entityManager.persist(new CategoryEntity(otherCategoryUuid, otherCategoryUuid));
        create(AUTHOR_UUID, Map.of("boardUuid", boardUuid, "categoryUuid", otherCategoryUuid,
                "title", title, "content", "특가 10%_할인")).andExpect(status().isCreated());
        create(OTHER_AUTHOR_UUID, Map.of("boardUuid", boardUuid, "title", title, "content", "특가 10%_할인"))
                .andExpect(status().isCreated());
        create(AUTHOR_UUID, Map.of("boardUuid", boardUuid, "title", "특가 10%_할인", "content", "특가 100원"))
                .andExpect(status().isCreated());

        for (String sort : List.of("latest", "popular")) {
            mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("categoryUuid", categoryUuid)
                            .param("authorUuid", AUTHOR_UUID).param("q", "%_").param("sort", sort).param("size", "1"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].postUuid").value(matchingPostUuid))
                    .andExpect(jsonPath("$.data.totalElements").value(1)).andExpect(jsonPath("$.data.hasNext").value(false));
        }
        mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("q", "글쓴이").param("page", "20"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.totalElements").value(3));
        mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("categoryUuid", UUID.randomUUID().toString()))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void returnsPersistedCountsAndEachViewersLikeOnBothReads() throws Exception {
        String postUuid = createTestPost();
        entityManager.persist(new PostLikeEntity(postUuid, AUTHOR_UUID, "CAREGIVER", LocalDateTime.now()));
        PostCommentFixture deletedParentPostCommentFixture = new PostCommentFixture(postUuid, null, true);
        entityManager.persist(deletedParentPostCommentFixture);
        entityManager.persist(new PostCommentFixture(postUuid, deletedParentPostCommentFixture.uuid, false));
        entityManager.persist(new PostCommentFixture(postUuid, null, false));
        entityManager.flush();
        entityManager.clear();

        for (boolean detail : List.of(false, true)) {
            String item = detail ? "$.data" : "$.data.content[0]";
            for (String viewer : List.of("", AUTHOR_UUID, OTHER_AUTHOR_UUID)) {
                MockHttpServletRequestBuilder mockHttpServletRequestBuilder = detail
                        ? get("/api/posts/{postUuid}", postUuid) : get("/api/posts").param("boardUuid", boardUuid);
                if (!viewer.isEmpty()) {
                    mockHttpServletRequestBuilder.header("X-Account-Id", viewer);
                }
                ResultActions resultActions = mockMvc.perform(mockHttpServletRequestBuilder).andExpect(status().isOk())
                        .andExpect(jsonPath(item + ".likeCount").value(1))
                        .andExpect(jsonPath(item + ".commentCount").value(2));
                if (viewer.isEmpty()) {
                    resultActions.andExpect(jsonPath(item + ".likedByMe").value(org.hamcrest.Matchers.nullValue()));
                } else {
                    resultActions.andExpect(jsonPath(item + ".likedByMe").value(viewer.equals(AUTHOR_UUID)));
                }
            }
        }
    }

    @Test
    void hidesModeratedPostsFromDetailsBothSortsAndTotals() throws Exception {
        String hiddenPostUuid = createTestPost();
        String publicPostUuid = createTestPost();
        entityManager.createQuery("update PostEntity p set p.hiddenAt = :now where p.uuid = :uuid")
                .setParameter("now", LocalDateTime.now()).setParameter("uuid", hiddenPostUuid).executeUpdate();
        entityManager.clear();
        for (String sort : List.of("latest", "popular")) {
            mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("sort", sort))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(1))
                    .andExpect(jsonPath("$.data.content[0].postUuid").value(publicPostUuid));
        }
        mockMvc.perform(get("/api/posts/{postUuid}", hiddenPostUuid).header("X-Account-Id", AUTHOR_UUID))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void readsAndEditsPostWithoutCreationSnapshot() throws Exception {
        String postUuid = UUID.randomUUID().toString();
        entityManager.persist(new PostEntity(postUuid, boardUuid, categoryUuid, AUTHOR_UUID,
                title, "기존 본문", LocalDateTime.of(2025, 1, 1, 12, 0), null));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get("/api/posts/{postUuid}", postUuid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").value("기존 본문"));
        edit(postUuid, AUTHOR_UUID, Map.of("content", "수정한 본문"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").value("수정한 본문"));
        assertThat(reloadPost(postUuid).getContent()).isEqualTo("수정한 본문");
    }

    @Test
    void readsPublicDetailWithoutLogin() throws Exception {
        String postUuid = createTestPost();

        mockMvc.perform(get("/api/posts/{postUuid}", postUuid))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.postUuid").value(postUuid))
                .andExpect(jsonPath("$.data.content").value("원래 본문")).andExpect(jsonPath("$.data.media").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.author.nickname").value("글쓴이"))
                .andExpect(jsonPath("$.data.likeCount").value(0))
                .andExpect(jsonPath("$.data.likedByMe").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.data.viewCount").doesNotHaveJsonPath());
    }

    @Test
    void handlesEmptyBoardsMissingFiltersAndDeletedPosts() throws Exception {
        mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.totalPages").value(0)).andExpect(jsonPath("$.data.size").value(20));
        mockMvc.perform(get("/api/posts")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(get("/api/posts").param("boardUuid", " ")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("page", "-1")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FILTER"));
        mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("size", "101")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FILTER"));
        mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("size", "x")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FILTER"));
        mockMvc.perform(get("/api/posts").param("boardUuid", UUID.randomUUID().toString())).andExpect(status().isNotFound());
        String postUuid = createTestPost();
        mockMvc.perform(delete("/api/posts/{postUuid}", postUuid).header("X-Account-Id", AUTHOR_UUID))
                .andExpect(status().isNoContent());
        entityManager.flush();
        mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0));
        mockMvc.perform(get("/api/posts/{postUuid}", postUuid)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/posts/{postUuid}", UUID.randomUUID().toString())).andExpect(status().isNotFound());
    }

    @Test
    void requiresCategoryAndCanonicalIdempotencyKey() throws Exception {
        Map<String, String> requestBody = new HashMap<>(Map.of("boardUuid", boardUuid, "title", title, "content", "본문"));
        String idempotencyKey = UUID.randomUUID().toString();
        submit(AUTHOR_UUID, idempotencyKey, requestBody).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        requestBody.put("categoryUuid", categoryUuid);
        submit(AUTHOR_UUID, null, requestBody).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        submit(AUTHOR_UUID, "1-1-1-1-1", requestBody).andExpect(status().isBadRequest());
        assertNoPost();
    }

    @Test
    void replaysOriginalResponseAfterEditAndRejectsDifferentInput() throws Exception {
        Map<String, String> requestBody = Map.of("boardUuid", boardUuid, "categoryUuid", categoryUuid, "title", title, "content", "본문");
        String idempotencyKey = UUID.randomUUID().toString();
        MockHttpServletResponse mockHttpServletResponse = submit(AUTHOR_UUID, idempotencyKey, requestBody)
                .andExpect(status().isCreated()).andReturn().getResponse();
        String responseBody = mockHttpServletResponse.getContentAsString(StandardCharsets.UTF_8);
        String postUuid = JsonPath.read(responseBody, "$.data.postUuid");
        assertThat(mockHttpServletResponse.containsHeader("Location")).isFalse();
        edit(postUuid, AUTHOR_UUID, Map.of("title", "바뀐 제목")).andExpect(status().isOk());
        entityManager.flush();
        entityManager.clear();
        submit(AUTHOR_UUID, idempotencyKey, requestBody).andExpect(status().isCreated()).andExpect(content().json(responseBody));
        submit(OTHER_AUTHOR_UUID, idempotencyKey, requestBody).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.postUuid").value(org.hamcrest.Matchers.not(postUuid)));
        Map<String, String> changedRequestBody = new HashMap<>(requestBody);
        changedRequestBody.put("content", "다른 본문");
        submit(AUTHOR_UUID, idempotencyKey, changedRequestBody).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_CONFLICT"));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentRegistrationsWithOneKeyCreateOnePost() throws Exception {
        ExecutorService executorService = Executors.newFixedThreadPool(4);
        try {
            String idempotencyKey = UUID.randomUUID().toString();
            Map<String, String> requestBody = Map.of("boardUuid", boardUuid, "categoryUuid", categoryUuid, "title", title, "content", "본문");
            Callable<String> registerPost = () -> {
                MockHttpServletResponse mockHttpServletResponse = submit(AUTHOR_UUID, idempotencyKey, requestBody)
                        .andExpect(status().isCreated()).andReturn().getResponse();
                return JsonPath.read(mockHttpServletResponse.getContentAsString(StandardCharsets.UTF_8), "$.data.postUuid");
            };
            List<Future<String>> postUuidFutures = executorService.invokeAll(List.of(registerPost, registerPost, registerPost, registerPost));
            String postUuid = postUuidFutures.get(0).get();
            assertThat(postUuid).isNotBlank();
            for (Future<String> postUuidFuture : postUuidFutures) {
                assertThat(postUuidFuture.get()).isEqualTo(postUuid);
            }
            assertThat(entityManager.createQuery("select count(p) from PostEntity p where p.boardUuid = :boardUuid", Long.class)
                    .setParameter("boardUuid", boardUuid).getSingleResult())
                    .isOne();
        } finally {
            executorService.shutdownNow();
            transactionTemplate.executeWithoutResult(status -> {
                entityManager.createQuery("delete from PostEntity p where p.boardUuid = :uuid")
                        .setParameter("uuid", boardUuid).executeUpdate();
                entityManager.createQuery("delete from BoardEntity b where b.uuid = :uuid")
                        .setParameter("uuid", boardUuid).executeUpdate();
                entityManager.createQuery("delete from CategoryEntity c where c.uuid = :uuid")
                        .setParameter("uuid", categoryUuid).executeUpdate();
                entityManager.createQuery("delete from MemberNicknameEntity n where n.memberUuid = :uuid")
                        .setParameter("uuid", AUTHOR_UUID).executeUpdate();
            });
        }
    }

    private PostEntity reloadPost(String postUuid) {
        entityManager.flush();
        entityManager.clear();
        return entityManager.createQuery("select p from PostEntity p where p.uuid = :uuid", PostEntity.class)
                .setParameter("uuid", postUuid).getSingleResult();
    }

    private void setSameCreatedAt(List<String> postUuids) {
        entityManager.createQuery("update PostEntity p set p.createdAt = :createdAt where p.uuid in :postUuids")
                .setParameter("createdAt", LocalDateTime.of(2026, 1, 1, 12, 0))
                .setParameter("postUuids", postUuids).executeUpdate();
        entityManager.clear();
    }

    @Entity
    @Table(name = "post_comment")
    static class PostCommentFixture {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        private String uuid;
        @Column(name = "post_uuid")
        private String postUuid;
        @Column(name = "author_uuid")
        private String authorUuid;
        @Column(name = "parent_comment_uuid")
        private String parentCommentUuid;
        private int depth;
        private String content;
        @Column(name = "created_at")
        private LocalDateTime createdAt;
        @Column(name = "deleted_at")
        private LocalDateTime deletedAt;

        protected PostCommentFixture() {
        }

        PostCommentFixture(String postUuid, String parentCommentUuid, boolean deleted) {
            this.uuid = UUID.randomUUID().toString();
            this.postUuid = postUuid;
            this.authorUuid = AUTHOR_UUID;
            this.parentCommentUuid = parentCommentUuid;
            this.depth = parentCommentUuid == null ? 0 : 1;
            this.content = "댓글";
            this.createdAt = LocalDateTime.now();
            this.deletedAt = deleted ? createdAt : null;
        }
    }

    private String createTestPost() throws Exception {
        MockHttpServletResponse mockHttpServletResponse = create(AUTHOR_UUID, Map.of("boardUuid", boardUuid,
                "title", title, "content", "원래 본문")).andExpect(status().isCreated()).andReturn().getResponse();
        entityManager.clear();
        return JsonPath.read(mockHttpServletResponse.getContentAsString(StandardCharsets.UTF_8), "$.data.postUuid");
    }

    private ResultActions edit(String postUuid, String authorUuid, Map<String, ?> requestBody) throws Exception {
        return mockMvc.perform(patch("/api/posts/{postUuid}", postUuid).header("X-Account-Id", authorUuid)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsBytes(requestBody)));
    }

    private ResultActions create(String accountUuid, Map<String, Object> requestBody) throws Exception {
        Map<String, Object> categorizedRequestBody = new HashMap<>(requestBody);
        categorizedRequestBody.putIfAbsent("categoryUuid", categoryUuid);
        return submit(accountUuid, UUID.randomUUID().toString(), categorizedRequestBody);
    }

    private ResultActions submit(String accountUuid, String idempotencyKey, Map<String, ?> requestBody) throws Exception {
        MockHttpServletRequestBuilder mockHttpServletRequestBuilder = post("/api/posts")
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsBytes(requestBody));
        if (idempotencyKey != null) {
            mockHttpServletRequestBuilder.header("Idempotency-Key", idempotencyKey);
        }
        if (accountUuid != null) {
            mockHttpServletRequestBuilder.header("X-Account-Id", accountUuid);
        }
        return mockMvc.perform(mockHttpServletRequestBuilder);
    }

    @AfterTransaction
    void assertNoPost() {
        assertThat(entityManager.createQuery("select count(p) from PostEntity p where p.title = :title", Long.class)
                .setParameter("title", title).getSingleResult()).isZero();
    }
}
