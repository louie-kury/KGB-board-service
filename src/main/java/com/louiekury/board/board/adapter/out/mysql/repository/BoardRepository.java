package com.louiekury.board.board.adapter.out.mysql.repository;

import com.louiekury.board.board.adapter.out.mysql.entity.BoardEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BoardRepository extends JpaRepository<BoardEntity, Long> {

    List<BoardEntity> findAllByOrderByIdAsc();

    boolean existsByUuid(String boardUuid);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select b from BoardEntity b where b.uuid = :boardUuid")
    Optional<BoardEntity> findForPostCreation(@Param("boardUuid") String boardUuid);

    boolean existsByName(String name);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<BoardEntity> findByUuid(String boardUuid);

    @Modifying
    @Query("delete from BoardEntity board where board.uuid = :uuid")
    int deleteByUuid(@Param("uuid") String boardUuid);
}
