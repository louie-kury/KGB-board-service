package com.louiekury.board.board.adapter.in.web;

import com.louiekury.board.board.adapter.in.web.mapper.BoardVoMapper;
import com.louiekury.board.board.application.port.in.command.CreateBoardUseCase;
import com.louiekury.board.board.application.port.in.command.DeleteBoardUseCase;
import com.louiekury.board.board.application.port.in.command.UpdateBoardUseCase;
import com.louiekury.board.board.application.port.in.dto.BoardResultDto;
import com.louiekury.board.board.application.port.in.query.GetBoardCategoriesUseCase;
import com.louiekury.board.board.application.port.in.query.GetBoardsUseCase;
import com.louiekury.board.category.adapter.in.web.mapper.CategoryVoMapper;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BoardController.class)
@Import({BoardVoMapper.class, CategoryVoMapper.class})
class BoardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreateBoardUseCase createBoardUseCase;

    @MockitoBean
    private DeleteBoardUseCase deleteBoardUseCase;

    @MockitoBean
    private UpdateBoardUseCase updateBoardUseCase;

    @MockitoBean
    private GetBoardsUseCase getBoardsUseCase;

    @MockitoBean
    private GetBoardCategoriesUseCase getBoardCategoriesUseCase;

    @ParameterizedTest
    @ValueSource(strings = {"1", "1-1-1-1-1"})
    void rejectsNonUuidBoardKeysBeforeWriting(String invalidBoardUuid) throws Exception {
        mockMvc.perform(patch("/api/boards/{boardUuid}", invalidBoardUuid).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"게시판\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/boards/{boardUuid}", invalidBoardUuid)).andExpect(status().isBadRequest());
        verifyNoInteractions(updateBoardUseCase, deleteBoardUseCase);
    }

    @Test
    @DisplayName("게시판이 없으면 로그인 없이 빈 목록을 조회한다")
    void returnsEmptyList() throws Exception {
        when(getBoardsUseCase.getBoards()).thenReturn(List.of());
        mockMvc.perform(get("/api/boards"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    @DisplayName("게시판 생성 결과의 공개 ID와 이름을 201로 반환한다")
    void createsBoard() throws Exception {
        String boardUuid = "caec91f1-98ac-4486-9860-a703a8a8b4de";
        when(createBoardUseCase.createBoard(argThat(boardCreateRequestDto -> "자유게시판".equals(boardCreateRequestDto.getName()))))
            .thenReturn(new BoardResultDto(boardUuid, "자유게시판"));

        mockMvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"자유게시판\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value(201))
            .andExpect(jsonPath("$.message").value("게시판을 생성했습니다."))
            .andExpect(jsonPath("$.data.boardUuid").value(boardUuid))
            .andExpect(jsonPath("$.data.id").doesNotHaveJsonPath())
            .andExpect(jsonPath("$.data.boardId").doesNotHaveJsonPath())
            .andExpect(jsonPath("$.data.name").value("자유게시판"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"name\":\"  \"}"})
    @DisplayName("게시판 이름이 없거나 공백이면 생성 요청을 거부한다")
    void rejectsMissingOrBlankName(String requestBody) throws Exception {
        assertInvalidRequest(requestBody);
    }

    @Test
    @DisplayName("게시판 이름이 100자를 초과하면 생성 요청을 거부한다")
    void rejectsLongName() throws Exception {
        assertInvalidRequest("{\"name\":\"" + "가".repeat(101) + "\"}");
    }

    private void assertInvalidRequest(String requestBody) throws Exception {
        mockMvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON).content(requestBody))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(createBoardUseCase);
    }
}
