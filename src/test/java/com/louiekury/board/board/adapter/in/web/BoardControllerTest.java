package com.louiekury.board.board.adapter.in.web;

import com.louiekury.board.board.application.createboard.BoardConflictException;
import com.louiekury.board.board.application.createboard.CreateBoardService;
import com.louiekury.board.board.application.getboards.GetBoardsService;
import com.louiekury.board.board.application.manageboard.BoardInUseException;
import com.louiekury.board.board.application.updateboard.UpdateBoardService;
import com.louiekury.board.board.application.deleteboard.DeleteBoardService;
import com.louiekury.board.board.application.port.out.CreateBoardPort;
import com.louiekury.board.board.application.port.out.GetBoardPort;
import com.louiekury.board.board.application.port.out.ManageBoardPort;
import com.louiekury.board.board.domain.Board;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
class BoardControllerTest {

    private final GetBoardPort port = mock(GetBoardPort.class);
    private final CreateBoardPort createPort = mock(CreateBoardPort.class);
    private final ManageBoardPort managePort = mock(ManageBoardPort.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
        new BoardController(new BoardWebAdapter(new GetBoardsService(port), new CreateBoardService(createPort),
            new UpdateBoardService(managePort), new DeleteBoardService(managePort))))
        .setControllerAdvice(new BoardExceptionHandler()).build();

    @Test
    @DisplayName("게시판이 있으면 공개 식별자와 이름을 반환한다")
    void returnsBoardList() throws Exception {
        UUID uuid = UUID.fromString("10000000-0000-4000-8000-000000000001");
        when(port.getBoards()).thenReturn(List.of(new Board(uuid, "자유게시판")));

        mvc.perform(get("/api/boards"))
            .andExpect(status().isOk())
            .andExpect(content().json("""
                {"data":[{"boardId":"10000000-0000-4000-8000-000000000001","name":"자유게시판"}]}
                """, org.springframework.test.json.JsonCompareMode.STRICT));
    }

    @Test
    @DisplayName("게시판이 없으면 빈 배열을 반환한다")
    void returnsEmptyList() throws Exception {
        when(port.getBoards()).thenReturn(List.of());

        mvc.perform(get("/api/boards"))
            .andExpect(status().isOk())
            .andExpect(content().json("{\"data\":[]}", org.springframework.test.json.JsonCompareMode.STRICT));
    }

    @Test
    @DisplayName("새 게시판을 저장하고 생성된 공개 식별자와 이름을 반환한다")
    void createsBoard() throws Exception {
        var result = mvc.perform(post("/api/boards")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"새 게시판\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.name").value("새 게시판"))
            .andReturn();
        var saved = ArgumentCaptor.forClass(Board.class);
        verify(createPort).save(saved.capture());
        assertEquals("새 게시판", saved.getValue().getName());
        jsonPath("$.data.boardId")
            .value(saved.getValue().getUuid().toString()).match(result);
    }

    @Test
    @DisplayName("이름이 공백이거나 100자를 초과하면 저장하지 않는다")
    void rejectsInvalidNames() throws Exception {
        for (String name : List.of("  ", "가".repeat(101))) {
            mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(createPort);
    }

    @Test
    @DisplayName("게시판 저장이 중복 키로 실패하면 충돌을 반환한다")
    void rejectsConflictingBoard() throws Exception {
        doThrow(new BoardConflictException(null)).when(createPort).save(any(Board.class));
        mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"새 게시판\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("BOARD_CONFLICT"));
    }

    @Test
    @DisplayName("게시판 이름은 보조 평면 문자도 한 글자로 계산한다")
    void countsUnicodeCodePointsForBoardName() throws Exception {
        String name = "🐾".repeat(100);
        mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.name").value(name));
        mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "🐾\"}"))
            .andExpect(status().isBadRequest());
    }

    private static final UUID BOARD_ID = UUID.fromString("10000000-0000-4000-8000-000000000001");

    @Test
    @DisplayName("게시판 이름을 변경하고 같은 공개 식별자를 반환한다")
    void updatesBoard() throws Exception {
        when(managePort.rename(BOARD_ID, "새 이름")).thenReturn(Optional.of(new Board(BOARD_ID, "새 이름")));
        mvc.perform(patch("/api/boards/{id}", BOARD_ID).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"새 이름\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.boardId").value(BOARD_ID.toString()))
            .andExpect(jsonPath("$.data.name").value("새 이름"));
    }

    @Test
    @DisplayName("없는 게시판은 수정하거나 삭제할 수 없다")
    void rejectsMissingBoard() throws Exception {
        mvc.perform(patch("/api/boards/{id}", BOARD_ID).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"새 이름\"}"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("BOARD_NOT_FOUND"));
        mvc.perform(delete("/api/boards/{id}", BOARD_ID))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("BOARD_NOT_FOUND"));
    }

    @Test
    @DisplayName("게시판을 삭제하면 본문 없이 성공한다")
    void deletesBoard() throws Exception {
        when(managePort.delete(BOARD_ID)).thenReturn(true);
        mvc.perform(delete("/api/boards/{id}", BOARD_ID))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));
    }

    @Test
    @DisplayName("공백 또는 100자를 넘는 이름으로 변경할 수 없다")
    void rejectsInvalidRename() throws Exception {
        for (String name : List.of("  ", "🐾".repeat(101))) {
            mvc.perform(patch("/api/boards/{id}", BOARD_ID).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isBadRequest());
        }
    }

    @Test
    @DisplayName("중복 이름으로 바꾸거나 사용 중인 게시판을 삭제하면 충돌을 반환한다")
    void rejectsConflicts() throws Exception {
        when(managePort.rename(BOARD_ID, "중복")).thenThrow(new BoardConflictException(null));
        when(managePort.delete(BOARD_ID)).thenThrow(new BoardInUseException(null));
        mvc.perform(patch("/api/boards/{id}", BOARD_ID).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"중복\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("BOARD_CONFLICT"));
        mvc.perform(delete("/api/boards/{id}", BOARD_ID))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("BOARD_IN_USE"));
    }
}
