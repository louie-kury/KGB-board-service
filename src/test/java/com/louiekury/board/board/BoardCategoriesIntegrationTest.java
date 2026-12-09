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

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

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
            mockMvc.perform(get(PATH, boardUuid))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[*].categoryUuid").value(categoryUuidList))
                    .andExpect(jsonPath("$.data[*].name").value(nameList));
        }
    }

    @Test
    void returnsEmptyArrayWhenNoCategoriesExist() throws Exception {
        mockMvc.perform(get(PATH, createBoard("empty")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void returnsNotFoundForUnknownBoardEvenWhenCategoriesExist() throws Exception {
        entityManager.persist(new CategoryEntity(UUID.randomUUID().toString(), "available"));
        mockMvc.perform(get(PATH, UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void rejectsMalformedBoardUuid() throws Exception {
        mockMvc.perform(get(PATH, "invalid-uuid")).andExpect(status().isBadRequest());
    }

    private String createBoard(String name) {
        String boardUuid = UUID.randomUUID().toString();
        entityManager.persist(new BoardEntity(boardUuid, name));
        return boardUuid;
    }
}
