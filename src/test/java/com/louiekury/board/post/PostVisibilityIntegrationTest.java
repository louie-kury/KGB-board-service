package com.louiekury.board.post;

import com.jayway.jsonpath.JsonPath;
import com.louiekury.board.board.adapter.out.mysql.entity.BoardEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.PostEntity;
import jakarta.persistence.EntityManager;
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

    private MockHttpServletRequestBuilder updateRequest(String postUuid) {
        return patch("/api/posts/{postUuid}", postUuid)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title":"수정한 제목","content":"수정한 본문"}
                        """);
    }
}
