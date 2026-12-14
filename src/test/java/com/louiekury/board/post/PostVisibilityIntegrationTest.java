package com.louiekury.board.post;

import com.jayway.jsonpath.JsonPath;
import com.louiekury.board.board.adapter.out.mysql.entity.BoardEntity;
import com.louiekury.board.category.adapter.out.mysql.entity.CategoryEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.MemberNicknameEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.PostEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.PostAttachmentCleanupEntity;
import com.louiekury.board.post.adapter.out.mysql.PostAttachmentCleanupWorker;
import com.louiekury.board.post.application.port.out.PostImageLinkPort;
import com.louiekury.board.post.domain.exception.PostImageLinkException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import java.util.List;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=${board.test.datasource.url:jdbc:h2:mem:post_visibility;MODE=MySQL}",
        "spring.datasource.username=${board.test.datasource.username:sa}",
        "spring.datasource.password=${board.test.datasource.password:}"
})
@AutoConfigureMockMvc
@Transactional
class PostVisibilityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @MockitoBean
    private PostImageLinkPort postImageLinkPort;

    @Autowired
    private PostAttachmentCleanupWorker postAttachmentCleanupWorker;

    @Test
    void createRejectsNullAttachmentBeforeMapping() throws Exception {
        String body = """
                {"boardUuid":"%s","title":"사진","content":"본문","mediaIds":[null]}
                """.formatted(UUID.randomUUID());
        mockMvc.perform(post("/api/posts").header("X-Account-Id", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsCurrentProfileOnExistingPostsForGuestsAndAuthors() throws Exception {
        String boardUuid = UUID.randomUUID().toString();
        String authorUuid = UUID.randomUUID().toString();
        String postUuid = UUID.randomUUID().toString();
        String profileMediaId = UUID.randomUUID().toString();
        LocalDateTime createdAt = LocalDateTime.now();
        entityManager.persist(new BoardEntity(boardUuid, "profile-" + boardUuid));
        entityManager.persist(new PostEntity(postUuid, boardUuid, null, authorUuid, "제목", "본문", createdAt));
        entityManager.persist(new PostEntity(UUID.randomUUID().toString(), boardUuid, null, UUID.randomUUID().toString(),
                "다른 글", "본문", createdAt.minusMinutes(1)));
        MemberNicknameEntity memberNicknameEntity = new MemberNicknameEntity(authorUuid, "쿠리");
        memberNicknameEntity.applyProfile("쿠리", profileMediaId, Instant.EPOCH, false);
        entityManager.persist(memberNicknameEntity);
        entityManager.flush();

        mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("sort", "latest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].author.memberUuid").value(authorUuid))
                .andExpect(jsonPath("$.data.content[0].author.nickname").value("쿠리"))
                .andExpect(jsonPath("$.data.content[0].author.profileMedia.mediaId").value(profileMediaId))
                .andExpect(jsonPath("$.data.content[0].author.profileImageUrl").value("/api/media/" + profileMediaId))
                .andExpect(jsonPath("$.data.content[0].author.profileMediaVo").doesNotExist())
                .andExpect(jsonPath("$.data.content[1].author.profileMedia").value(org.hamcrest.Matchers.nullValue()));
        mockMvc.perform(get("/api/posts/{postUuid}", postUuid).header("X-Account-Id", authorUuid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.author.profileMedia.mediaId").value(profileMediaId))
                .andExpect(jsonPath("$.data.author.profileImageUrl").value("/api/media/" + profileMediaId));
        memberNicknameEntity.applyProfile("새이름", null, Instant.EPOCH.plusSeconds(1), false);
        entityManager.flush();
        mockMvc.perform(get("/api/posts/{postUuid}", postUuid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.author.nickname").value("새이름"))
                .andExpect(jsonPath("$.data.author.profileMedia").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.data.author.profileImageUrl").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void listAndDetailReturnStoredViewAndLikeCounts() throws Exception {
        String boardUuid = UUID.randomUUID().toString();
        String authorUuid = UUID.randomUUID().toString();
        String popularPostUuid = UUID.randomUUID().toString();
        String newerPostUuid = UUID.randomUUID().toString();
        LocalDateTime createdAt = LocalDateTime.now();
        entityManager.persist(new BoardEntity(boardUuid, "counts-" + boardUuid));
        entityManager.persist(new PostEntity(popularPostUuid, boardUuid, null, authorUuid,
                "인기 글", "본문", createdAt));
        entityManager.persist(new PostEntity(newerPostUuid, boardUuid, null, authorUuid,
                "최신 글", "본문", createdAt.plusMinutes(1)));
        entityManager.createQuery("""
                        update PostEntity postEntity set postEntity.viewCount = 23, postEntity.likeCount = 4
                        where postEntity.uuid = :postUuid
                        """)
                .setParameter("postUuid", popularPostUuid)
                .executeUpdate();

        mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("sort", "popular"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].postUuid").value(popularPostUuid))
                .andExpect(jsonPath("$.data.content[0].viewCount").value(23))
                .andExpect(jsonPath("$.data.content[0].likeCount").value(4))
                .andExpect(jsonPath("$.data.content[0].commentCount").value(0))
                .andExpect(jsonPath("$.data.content[1].postUuid").value(newerPostUuid))
                .andExpect(jsonPath("$.data.content[1].viewCount").value(0))
                .andExpect(jsonPath("$.data.content[1].likeCount").value(0))
                .andExpect(jsonPath("$.data.content[1].commentCount").value(0));
        mockMvc.perform(get("/api/posts/{postUuid}", popularPostUuid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.viewCount").value(23))
                .andExpect(jsonPath("$.data.likeCount").value(4));
    }

    @Test
    void documentsCountsOnEachPostInTheList() throws Exception {
        mockMvc.perform(get("/api/docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.schemas.PostPageResponseVo.properties.content.items['$ref']")
                        .value("#/components/schemas/GetPostSummaryResponseVo"))
                .andExpect(jsonPath("$.components.schemas.GetPostSummaryResponseVo.properties.likeCount.format").value("int64"))
                .andExpect(jsonPath("$.components.schemas.GetPostSummaryResponseVo.properties.commentCount.format").value("int64"));
    }

    @Test
    void onlyTheAuthorCanUpdateAnExistingPost() throws Exception {
        String boardUuid = UUID.randomUUID().toString();
        String postUuid = UUID.randomUUID().toString();
        String authorUuid = UUID.randomUUID().toString();
        entityManager.persist(new BoardEntity(boardUuid, "update-" + boardUuid));
        entityManager.persist(new PostEntity(postUuid, boardUuid, null, authorUuid, "원래 제목", "원래 본문",
                LocalDateTime.now()));
        entityManager.flush();

        mockMvc.perform(updateRequest(postUuid)).andExpect(status().isUnauthorized());
        mockMvc.perform(updateRequest(postUuid).header("X-Account-Id", UUID.randomUUID().toString()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.message").value("게시글 작성자만 수정할 수 있습니다."));
        mockMvc.perform(get("/api/posts/{postUuid}", postUuid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("원래 제목"))
                .andExpect(jsonPath("$.data.content").value("원래 본문"));
        mockMvc.perform(updateRequest(postUuid).header("X-Account-Id", authorUuid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("수정한 제목"))
                .andExpect(jsonPath("$.data.content").value("수정한 본문"));
    }

    @Test
    void deletionSetsTimestampAndExcludesOnlyTheDeletedPostFromListCountAndDetail() throws Exception {
        String boardUuid = UUID.randomUUID().toString();
        String authorUuid = UUID.randomUUID().toString();
        String remainingPostUuid = UUID.randomUUID().toString();
        entityManager.persist(new BoardEntity(boardUuid, "visibility-" + boardUuid));
        entityManager.persist(new PostEntity(remainingPostUuid, boardUuid, null, authorUuid,
                "남아 있는 글", "본문", LocalDateTime.now()));

        String responseBody = mockMvc.perform(post("/api/posts")
                        .header("X-Account-Id", authorUuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"boardUuid":"%s","title":"삭제할 글","content":"본문"}
                                """.formatted(boardUuid)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String postUuid = JsonPath.read(responseBody, "$.data.postUuid");
        mockMvc.perform(get("/api/posts/{postUuid}", postUuid))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/posts/{postUuid}", postUuid).header("X-Account-Id", authorUuid))
                .andExpect(status().isNoContent());
        entityManager.flush();
        entityManager.clear();
        LocalDateTime deletedAt = entityManager.createQuery(
                        "select postEntity.deletedAt from PostEntity postEntity where postEntity.uuid = :postUuid",
                        LocalDateTime.class)
                .setParameter("postUuid", postUuid)
                .getSingleResult();
        assertNotNull(deletedAt);
        assertNotNull(entityManager.find(PostAttachmentCleanupEntity.class, postUuid));
        UUID deletedPostId = UUID.fromString(postUuid);
        UUID uploaderId = UUID.fromString(authorUuid);
        doThrow(new PostImageLinkException()).doNothing().when(postImageLinkPort)
                .replace(deletedPostId, List.of(), uploaderId);
        postAttachmentCleanupWorker.processPending();
        entityManager.flush();
        assertNotNull(entityManager.find(PostAttachmentCleanupEntity.class, postUuid));
        entityManager.createQuery("update PostAttachmentCleanupEntity e set e.nextAttemptAt = :now where e.postUuid = :id")
                .setParameter("now", java.time.Instant.now().minusSeconds(1)).setParameter("id", postUuid).executeUpdate();
        entityManager.clear();
        postAttachmentCleanupWorker.processPending();
        entityManager.flush();
        assertNull(entityManager.find(PostAttachmentCleanupEntity.class, postUuid));
        verify(postImageLinkPort, times(2)).replace(deletedPostId, List.of(), uploaderId);
        mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].postUuid").value(remainingPostUuid));
        mockMvc.perform(get("/api/posts/{postUuid}", postUuid))
                .andExpect(status().isNotFound());
        String otherAccountUuid = UUID.randomUUID().toString();
        mockMvc.perform(updateRequest(postUuid).header("X-Account-Id", otherAccountUuid))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mockMvc.perform(updateRequest(UUID.randomUUID().toString()).header("X-Account-Id", authorUuid))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void seededHealthCategoryCanBeUsedForCreationAndFiltering() throws Exception {
        entityManager.persist(new CategoryEntity("ct000000-0000-4000-8000-000000000001", "건강"));
        entityManager.flush();
        entityManager.clear();
        String categories = mockMvc.perform(get("/api/categories").param("q", "건강"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String categoryUuid = JsonPath.read(categories, "$.data.content[0].categoryUuid");
        assertCategoryRoundTrip(UUID.fromString(categoryUuid).toString());
    }

    @Test
    void editingTextKeepsTheSelectedCategoryInDetailAndFilteredList() throws Exception {
        String categoryUuid = UUID.randomUUID().toString();
        entityManager.persist(new CategoryEntity(categoryUuid, "qa-category"));
        assertCategoryRoundTrip(categoryUuid);
    }

    private void assertCategoryRoundTrip(String categoryUuid) throws Exception {
        String boardUuid = UUID.randomUUID().toString();
        String authorUuid = UUID.randomUUID().toString();
        entityManager.persist(new BoardEntity(boardUuid, "qa-board"));
        entityManager.flush();

        String responseBody = mockMvc.perform(post("/api/posts").header("X-Account-Id", authorUuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"boardUuid":"%s","categoryUuid":"%s","title":"제목","content":"본문"}
                                """.formatted(boardUuid, categoryUuid)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.category.categoryUuid").value(categoryUuid))
                .andReturn().getResponse().getContentAsString();
        String postUuid = JsonPath.read(responseBody, "$.data.postUuid");
        mockMvc.perform(updateRequest(postUuid).header("X-Account-Id", authorUuid))
                .andExpect(status().isOk());
        entityManager.flush();
        entityManager.clear();
        mockMvc.perform(get("/api/posts/{postUuid}", postUuid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.category.categoryUuid").value(categoryUuid));
        mockMvc.perform(get("/api/posts").param("boardUuid", boardUuid).param("categoryUuid", categoryUuid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].postUuid").value(postUuid));
    }

    @Test
    void replacesPhotosOnlyWhenListIsPresentAndAuthorMatches() throws Exception {
        UUID postUuid = UUID.randomUUID();
        UUID authorUuid = UUID.randomUUID();
        UUID mediaId = UUID.randomUUID();
        String boardUuid = UUID.randomUUID().toString();
        entityManager.persist(new BoardEntity(boardUuid, "photos-" + boardUuid));
        entityManager.persist(new PostEntity(postUuid.toString(), boardUuid, null, authorUuid.toString(),
                "제목", "본문", LocalDateTime.now()));
        mockMvc.perform(updateRequest(postUuid.toString()).header("X-Account-Id", authorUuid))
                .andExpect(status().isOk());
        String body = "{\"mediaIds\":[\"" + mediaId + "\"]}";
        mockMvc.perform(updateRequest(postUuid.toString()).content(body).header("X-Account-Id", UUID.randomUUID()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(postImageLinkPort);
        mockMvc.perform(updateRequest(postUuid.toString()).content(body).header("X-Account-Id", authorUuid))
                .andExpect(status().isOk());
        verify(postImageLinkPort).replace(postUuid, List.of(mediaId), authorUuid);
        mockMvc.perform(updateRequest(postUuid.toString()).content("{\"mediaIds\":[]}").header("X-Account-Id", authorUuid))
                .andExpect(status().isOk());
        verify(postImageLinkPort).replace(postUuid, List.of(), authorUuid);
        doThrow(new PostImageLinkException()).when(postImageLinkPort).replace(postUuid, List.of(), authorUuid);
        mockMvc.perform(updateRequest(postUuid.toString()).content("{\"title\":\"저장된 제목\",\"mediaIds\":[]}")
                        .header("X-Account-Id", authorUuid))
                .andExpect(status().isBadGateway());
        mockMvc.perform(get("/api/posts/{postUuid}", postUuid))
                .andExpect(jsonPath("$.data.title").value("저장된 제목"));
    }

    private MockHttpServletRequestBuilder updateRequest(String postUuid) {
        return patch("/api/posts/{postUuid}", postUuid)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title":"수정한 제목","content":"수정한 본문"}
                        """);
    }
}
