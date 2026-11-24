package com.louiekury.board.board.adapter.out.persistence;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
interface BoardJpaRepository extends JpaRepository<BoardJpaEntity, Long> {
    List<BoardJpaEntity> findAllByOrderByIdAsc();

    Optional<BoardJpaEntity> findByUuid(String uuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BoardJpaEntity b where b.uuid = :uuid")
    Optional<BoardJpaEntity> findForUpdate(@Param("uuid") String uuid);
}
