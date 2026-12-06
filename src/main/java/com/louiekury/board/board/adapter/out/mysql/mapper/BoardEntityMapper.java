package com.louiekury.board.board.adapter.out.mysql.mapper;

import com.louiekury.board.board.adapter.out.mysql.entity.BoardEntity;
import com.louiekury.board.board.domain.model.BoardDomain;
import org.springframework.stereotype.Component;

@Component
public class BoardEntityMapper {

    public BoardEntity toBoard(BoardDomain boardDomain) {
        return new BoardEntity(boardDomain.getBoardUuid(), boardDomain.getName());
    }

    public BoardDomain toDomain(BoardEntity boardEntity) {
        return BoardDomain.fromPersistence(boardEntity.getUuid(), boardEntity.getName());
    }
}
