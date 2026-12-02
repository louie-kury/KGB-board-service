package com.louiekury.board.board.adapter.in.web.mapper;

import com.louiekury.board.board.adapter.in.web.vo.BoardCreateRequestVo;
import com.louiekury.board.board.adapter.in.web.vo.BoardUpdateRequestVo;
import com.louiekury.board.board.adapter.in.web.vo.BoardResponseVo;
import com.louiekury.board.board.application.port.in.dto.BoardCreateRequestDto;
import com.louiekury.board.board.application.port.in.dto.BoardUpdateRequestDto;
import com.louiekury.board.board.application.port.in.dto.BoardResultDto;
import org.springframework.stereotype.Component;

@Component
public class BoardVoMapper {

    public BoardCreateRequestDto toCreateRequestDto(BoardCreateRequestVo request) {
        return BoardCreateRequestDto.builder().name(request.getName()).build();
    }

    public BoardUpdateRequestDto toUpdateRequestDto(BoardUpdateRequestVo request) {
        return BoardUpdateRequestDto.builder().name(request.getName()).build();
    }

    public BoardResponseVo toResponseVo(BoardResultDto result) {
        return new BoardResponseVo(result.getUuid(), result.getName());
    }
}
