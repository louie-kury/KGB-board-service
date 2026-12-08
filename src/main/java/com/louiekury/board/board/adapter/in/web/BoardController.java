package com.louiekury.board.board.adapter.in.web;

import com.louiekury.board.board.adapter.in.web.mapper.BoardVoMapper;
import com.louiekury.board.board.adapter.in.web.vo.BoardCreateRequestVo;
import com.louiekury.board.board.adapter.in.web.vo.BoardUpdateRequestVo;
import com.louiekury.board.board.adapter.in.web.vo.BoardResponseVo;
import com.louiekury.board.board.application.port.in.command.CreateBoardUseCase;
import com.louiekury.board.board.application.port.in.command.DeleteBoardUseCase;
import com.louiekury.board.board.application.port.in.command.UpdateBoardUseCase;
import com.louiekury.board.board.application.port.in.dto.BoardResultDto;
import com.louiekury.board.board.application.port.in.query.GetBoardsUseCase;
import com.louiekury.board.common.response.BaseResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.louiekury.board.common.UuidFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "게시판")
@RestController
@RequestMapping("/api/boards")
public class BoardController {

    private final CreateBoardUseCase createBoardUseCase;
    private final DeleteBoardUseCase deleteBoardUseCase;
    private final UpdateBoardUseCase updateBoardUseCase;
    private final BoardVoMapper boardVoMapper;
    private final GetBoardsUseCase getBoardsUseCase;

    public BoardController(CreateBoardUseCase createBoardUseCase, DeleteBoardUseCase deleteBoardUseCase,
                           UpdateBoardUseCase updateBoardUseCase, BoardVoMapper boardVoMapper,
                           GetBoardsUseCase getBoardsUseCase) {
        this.createBoardUseCase = createBoardUseCase;
        this.deleteBoardUseCase = deleteBoardUseCase;
        this.updateBoardUseCase = updateBoardUseCase;
        this.boardVoMapper = boardVoMapper;
        this.getBoardsUseCase = getBoardsUseCase;
    }

    @SecurityRequirements
    @Operation(summary = "게시판 목록 조회", description = "로그인 없이 게시판 목록을 조회합니다.")
    @GetMapping
    public BaseResponseEntity<List<BoardResponseVo>> getBoards() {
        return BaseResponseEntity.ok(getBoardsUseCase.getBoards().stream().map(boardVoMapper::toResponseVo).toList());
    }

    @Operation(summary = "게시판 생성")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponseEntity<BoardResponseVo> createBoard(@Valid @RequestBody BoardCreateRequestVo boardCreateRequestVo) {
        BoardResultDto boardResultDto = createBoardUseCase.createBoard(
                boardVoMapper.toCreateRequestDto(boardCreateRequestVo));
        return BaseResponseEntity.created(boardVoMapper.toResponseVo(boardResultDto), "게시판을 생성했습니다.");
    }

    @Operation(summary = "게시판 이름 수정")
    @PatchMapping("/{boardUuid}")
    public BaseResponseEntity<BoardResponseVo> updateBoard(
            @PathVariable @Pattern(regexp = UuidFormat.REGEX) String boardUuid,
            @Valid @RequestBody BoardUpdateRequestVo boardUpdateRequestVo) {
        BoardResultDto boardResultDto = updateBoardUseCase.updateBoard(
                boardUuid, boardVoMapper.toUpdateRequestDto(boardUpdateRequestVo));
        return BaseResponseEntity.ok(boardVoMapper.toResponseVo(boardResultDto), "게시판 이름을 수정했습니다.");
    }

    @Operation(summary = "게시판 삭제")
    @DeleteMapping("/{boardUuid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBoard(@PathVariable @Pattern(regexp = UuidFormat.REGEX) String boardUuid) {
        deleteBoardUseCase.deleteBoard(boardUuid);
    }

}
