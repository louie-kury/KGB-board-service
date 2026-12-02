package com.louiekury.board.board.application.port.out;

import com.louiekury.board.board.domain.model.BoardDomain;

import java.util.Optional;

public interface BoardRepositoryPort {

    void save(BoardDomain board);

    boolean existsByName(String name);

    Optional<BoardDomain> updateName(String uuid, String name);

    boolean deleteByUuid(String uuid);
}
