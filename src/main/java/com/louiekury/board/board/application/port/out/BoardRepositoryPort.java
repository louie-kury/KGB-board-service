package com.louiekury.board.board.application.port.out;

import com.louiekury.board.board.domain.model.BoardDomain;

import java.util.Optional;

public interface BoardRepositoryPort {

    void save(BoardDomain boardDomain);

    boolean existsByName(String name);

    Optional<BoardDomain> updateName(String boardUuid, String name);

    boolean deleteByUuid(String boardUuid);
}
