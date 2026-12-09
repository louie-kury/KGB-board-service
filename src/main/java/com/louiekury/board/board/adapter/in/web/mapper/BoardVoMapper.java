package com.louiekury.board.board.adapter.in.web.mapper;

import com.louiekury.board.board.adapter.in.web.vo.BoardCreateRequestVo;
import com.louiekury.board.board.adapter.in.web.vo.BoardUpdateRequestVo;
import com.louiekury.board.board.adapter.in.web.vo.BoardResponseVo;
import com.louiekury.board.board.application.port.in.dto.BoardCreateRequestDto;
import com.louiekury.board.board.application.port.in.dto.BoardUpdateRequestDto;
import com.louiekury.board.board.application.port.in.dto.BoardResultDto;
import com.louiekury.board.board.application.port.in.dto.GetBoardCategoriesCommand;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class BoardVoMapper {

    public GetBoardCategoriesCommand toGetBoardCategoriesCommand(String boardUuid) {
        return new GetBoardCategoriesCommand(UUID.fromString(boardUuid));
    }

    public BoardCreateRequestDto toCreateRequestDto(BoardCreateRequestVo boardCreateRequestVo) {
        return BoardCreateRequestDto.builder().name(boardCreateRequestVo.getName()).build();
    }

    public BoardUpdateRequestDto toUpdateRequestDto(BoardUpdateRequestVo boardUpdateRequestVo) {
        return BoardUpdateRequestDto.builder().name(boardUpdateRequestVo.getName()).build();
    }

    public BoardResponseVo toResponseVo(BoardResultDto boardResultDto) {
        return new BoardResponseVo(boardResultDto.getBoardUuid(), boardResultDto.getName());
    }
}
