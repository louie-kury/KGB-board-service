package com.louiekury.board.board;

import com.louiekury.board.board.adapter.out.mysql.entity.BoardEntity;
import com.louiekury.board.category.adapter.out.mysql.entity.CategoryEntity;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=${board.test.datasource.url:jdbc:h2:mem:board_categories;MODE=MySQL}",
        "spring.datasource.username=${board.test.datasource.username:sa}",
        "spring.datasource.password=${board.test.datasource.password:}"
})
@AutoConfigureMockMvc
@Transactional
class BoardCategoriesIntegrationTest {

    private static final String PATH = "/api/boards/{boardUuid}/categories";
    private static final String ACCOUNT_HEADER = "X-Account-Id";
    private static final String ACCOUNT_UUID = "a1000000-0000-4000-8000-000000000001";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Test
    void anonymousRequestsCanListBoardsAndCategoriesButCannotReadBoardCategoryOptions() throws Exception {
        String boardUuid = createBoard("public-board");
        mockMvc.perform(get("/api/boards"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].boardUuid").value(hasItem(boardUuid)));
        mockMvc.perform(get(PATH, boardUuid)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    void authenticatedMemberCanSearchCategoryList() throws Exception {
        String categoryUuid = UUID.randomUUID().toString();
        entityManager.persist(new CategoryEntity(categoryUuid, "일상"));
        mockMvc.perform(get("/api/categories").param("q", "일상").header(ACCOUNT_HEADER, ACCOUNT_UUID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].categoryUuid").value(categoryUuid));
    }

    @Test
    void boardCategoryOptionsValidateAccountHeadersAndPublicListIgnoresThem() throws Exception {
        String boardUuid = createBoard("account-header");
        mockMvc.perform(get(PATH, boardUuid).header(ACCOUNT_HEADER, "invalid"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/categories").header(ACCOUNT_HEADER, ACCOUNT_UUID, ACCOUNT_UUID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    void listsAllCommonCategoriesForEachBoardBeforeAnyPostExists() throws Exception {
        String firstBoardUuid = createBoard("first");
        String secondBoardUuid = createBoard("second");
        List<String> categoryUuidList = new ArrayList<>();
        List<String> nameList = new ArrayList<>();
        for (int index = 0; index < 21; index++) {
            categoryUuidList.add(UUID.randomUUID().toString());
            nameList.add("category-" + (100 + index));
        }
        for (int index = nameList.size() - 1; index >= 0; index--) {
            entityManager.persist(new CategoryEntity(categoryUuidList.get(index), nameList.get(index)));
        }
        entityManager.flush();
        for (String boardUuid : List.of(firstBoardUuid, secondBoardUuid)) {
            mockMvc.perform(get(PATH, boardUuid).header(ACCOUNT_HEADER, ACCOUNT_UUID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[*].categoryUuid").value(categoryUuidList))
                    .andExpect(jsonPath("$.data[*].name").value(nameList));
        }
    }

    @Test
    void returnsEmptyArrayWhenNoCategoriesExist() throws Exception {
        mockMvc.perform(get(PATH, createBoard("empty")).header(ACCOUNT_HEADER, ACCOUNT_UUID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void returnsNotFoundForUnknownBoardEvenWhenCategoriesExist() throws Exception {
        entityManager.persist(new CategoryEntity(UUID.randomUUID().toString(), "available"));
        mockMvc.perform(get(PATH, UUID.randomUUID()).header(ACCOUNT_HEADER, ACCOUNT_UUID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void rejectsMalformedBoardUuid() throws Exception {
        mockMvc.perform(get(PATH, "invalid-uuid").header(ACCOUNT_HEADER, ACCOUNT_UUID))
                .andExpect(status().isBadRequest());
    }

    private String createBoard(String name) {
        String boardUuid = UUID.randomUUID().toString();
        entityManager.persist(new BoardEntity(boardUuid, name));
        return boardUuid;
    }
}
