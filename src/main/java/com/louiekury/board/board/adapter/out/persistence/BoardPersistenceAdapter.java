package com.louiekury.board.board.adapter.out.persistence;

import com.louiekury.board.board.application.createboard.BoardConflictException;
import com.louiekury.board.board.application.manageboard.BoardInUseException;
import com.louiekury.board.board.application.port.out.CreateBoardPort;
import com.louiekury.board.board.application.port.out.GetBoardPort;
import com.louiekury.board.board.application.port.out.ManageBoardPort;
import com.louiekury.board.board.domain.Board;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
@Repository
@RequiredArgsConstructor
@Transactional(readOnly = true)
class BoardPersistenceAdapter implements GetBoardPort, CreateBoardPort, ManageBoardPort {
    private final BoardJpaRepository repository;

    private static Board toDomain(BoardJpaEntity entity) {
        return new Board(UUID.fromString(entity.getUuid()), entity.getName());
    }

    @Override
    public List<Board> getBoards() {
        return repository.findAllByOrderByIdAsc().stream()
                .map(BoardPersistenceAdapter::toDomain)
                .toList();
    }

    @Override
    public Optional<Board> getBoardByUuid(UUID uuid) {
        return repository.findByUuid(uuid.toString()).map(BoardPersistenceAdapter::toDomain);
    }

    @Override
    @Transactional
    public void save(Board board) {
        try {
            repository.saveAndFlush(new BoardJpaEntity(board.getUuid().toString(), board.getName()));
        } catch (DataIntegrityViolationException exception) {
            // MySQL reports duplicate unique keys with error 1062.
            if (hasMysqlError(exception, 1062)) {
                throw new BoardConflictException(exception);
            }
            throw exception;
        }
    }

    @Override
    @Transactional
    public Optional<Board> rename(UUID boardId, String name) {
        return repository.findForUpdate(boardId.toString()).map(entity -> {
            entity.rename(name);
            try {
                repository.flush();
            } catch (DataIntegrityViolationException exception) {
                if (hasMysqlError(exception, 1062)) {
                    throw new BoardConflictException(exception);
                }
                throw exception;
            }
            return toDomain(entity);
        });
    }

    @Override
    @Transactional
    public boolean delete(UUID boardId) {
        var entity = repository.findForUpdate(boardId.toString());
        if (entity.isEmpty()) {
            return false;
        }
        try {
            repository.delete(entity.get());
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            if (hasMysqlError(exception, 1451)) {
                throw new BoardInUseException(exception);
            }
            throw exception;
        }
        return true;
    }

    private static boolean hasMysqlError(DataIntegrityViolationException exception, int errorCode) {
        return exception.getMostSpecificCause() instanceof SQLException sql && sql.getErrorCode() == errorCode;
    }
}
