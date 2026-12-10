package com.louiekury.board.board.adapter.in.web;

import com.louiekury.board.board.adapter.in.web.mapper.BoardVoMapper;
import com.louiekury.board.board.adapter.in.web.vo.BoardCreateRequestVo;
import com.louiekury.board.board.adapter.in.web.vo.BoardUpdateRequestVo;
import com.louiekury.board.board.adapter.in.web.vo.BoardResponseVo;
import com.louiekury.board.board.application.port.in.command.CreateBoardUseCase;
import com.louiekury.board.board.application.port.in.command.DeleteBoardUseCase;
import com.louiekury.board.board.application.port.in.command.UpdateBoardUseCase;
import com.louiekury.board.board.application.port.in.dto.BoardResultDto;
import com.louiekury.board.board.application.port.in.dto.GetBoardCategoriesCommand;
import com.louiekury.board.board.application.port.in.query.GetBoardCategoriesUseCase;
import com.louiekury.board.board.application.port.in.query.GetBoardsUseCase;
import com.louiekury.board.category.adapter.in.web.mapper.CategoryVoMapper;
import com.louiekury.board.category.adapter.in.web.vo.GetCategoryResponseVo;
import com.louiekury.board.common.response.BaseResponseEntity;
import com.louiekury.board.common.web.GatewayAccountHeader;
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
import org.springframework.web.context.request.WebRequest;

@Tag(name = "게시판")
@RestController
@RequestMapping("/api/boards")
public class BoardController {

    private final CreateBoardUseCase createBoardUseCase;
    private final DeleteBoardUseCase deleteBoardUseCase;
    private final UpdateBoardUseCase updateBoardUseCase;
    private final BoardVoMapper boardVoMapper;
    private final GetBoardsUseCase getBoardsUseCase;
    private final GetBoardCategoriesUseCase getBoardCategoriesUseCase;
    private final CategoryVoMapper categoryVoMapper;

    public BoardController(CreateBoardUseCase createBoardUseCase, DeleteBoardUseCase deleteBoardUseCase,
                           UpdateBoardUseCase updateBoardUseCase, BoardVoMapper boardVoMapper,
                           GetBoardsUseCase getBoardsUseCase, GetBoardCategoriesUseCase getBoardCategoriesUseCase,
                           CategoryVoMapper categoryVoMapper) {
        this.createBoardUseCase = createBoardUseCase;
        this.deleteBoardUseCase = deleteBoardUseCase;
        this.updateBoardUseCase = updateBoardUseCase;
        this.boardVoMapper = boardVoMapper;
        this.getBoardsUseCase = getBoardsUseCase;
        this.getBoardCategoriesUseCase = getBoardCategoriesUseCase;
        this.categoryVoMapper = categoryVoMapper;
    }

    @SecurityRequirements
    @Operation(summary = "게시판 목록 조회", description = "로그인 없이 게시판 목록을 조회합니다.")
    @GetMapping
    public BaseResponseEntity<List<BoardResponseVo>> getBoards() {
        return BaseResponseEntity.ok(getBoardsUseCase.getBoards().stream().map(boardVoMapper::toResponseVo).toList());
    }

    /**
     * 글쓰기 화면에서 선택할 수 있는 공통 카테고리를 조회한다.
     * 요청 예시: {@code GET /board-service/api/boards/bd000000-0000-4000-8000-000000000001/categories}
     * <p>200 응답의 data 배열에 각 카테고리의 categoryUuid와 name을 담는다.
     * 등록된 카테고리가 없으면 빈 배열을, 게시판이 없으면 404를 반환한다.
     */
    @Operation(summary = "게시판 카테고리 선택 목록 조회", description = "로그인한 회원이 게시판에서 선택할 수 있는 공통 카테고리를 이름순으로 조회합니다.")
    @GetMapping("/{boardUuid}/categories")
    public BaseResponseEntity<List<GetCategoryResponseVo>> getBoardCategories(
            WebRequest webRequest, @PathVariable @Pattern(regexp = UuidFormat.REGEX) String boardUuid) {
        GatewayAccountHeader.require(webRequest);
        GetBoardCategoriesCommand getBoardCategoriesCommand = boardVoMapper.toGetBoardCategoriesCommand(boardUuid);
        return BaseResponseEntity.ok(getBoardCategoriesUseCase.getBoardCategories(getBoardCategoriesCommand).stream()
                .map(categoryVoMapper::toGetCategoryResponseVo)
                .toList());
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
