package com.louiekury.board.board.adapter.out.mysql;

import com.louiekury.board.board.adapter.out.mysql.mapper.BoardEntityMapper;
import com.louiekury.board.board.adapter.out.mysql.repository.BoardRepository;
import com.louiekury.board.board.application.port.out.BoardQueryPort;
import com.louiekury.board.board.application.port.out.BoardRepositoryPort;
import com.louiekury.board.board.domain.exception.BoardInUseException;
import com.louiekury.board.board.domain.exception.BoardNameAlreadyExistsException;
import com.louiekury.board.board.domain.model.BoardDomain;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
public class BoardRepositoryAdapter implements BoardRepositoryPort, BoardQueryPort {

    private static final int MYSQL_ROW_IS_REFERENCED = 1451;

    private final BoardRepository boardRepository;
    private final BoardEntityMapper boardEntityMapper;

    public BoardRepositoryAdapter(BoardRepository boardRepository, BoardEntityMapper boardEntityMapper) {
        this.boardRepository = boardRepository;
        this.boardEntityMapper = boardEntityMapper;
    }

    @Override
    public List<BoardDomain> getBoards() {
        return boardRepository.findAllByOrderByIdAsc().stream()
                .map(boardEntityMapper::toDomain)
                .toList();
    }

    @Override
    public void save(BoardDomain board) {
        try {
            boardRepository.saveAndFlush(boardEntityMapper.toBoard(board));
        } catch (DataIntegrityViolationException exception) {
            throw translateNameConflict(exception);
        }
    }

    @Override
    public boolean existsByName(String name) {
        return boardRepository.existsByName(name);
    }

    @Override
    public Optional<BoardDomain> updateName(String uuid, String name) {
        try {
            return boardRepository.findByUuid(uuid).map(entity -> {
                entity.updateName(name);
                boardRepository.flush();
                return boardEntityMapper.toDomain(entity);
            });
        } catch (DataIntegrityViolationException exception) {
            throw translateNameConflict(exception);
        }
    }

    private RuntimeException translateNameConflict(DataIntegrityViolationException exception) {
        if (exception.getCause() instanceof ConstraintViolationException violation) {
            String key = violation.getConstraintName();
            if ("board.uk_board_name".equals(key) || "uk_board_name".equals(key)) {
                return new BoardNameAlreadyExistsException(exception);
            }
        }
        return exception;
    }

    @Override
    public boolean deleteByUuid(String uuid) {
        try {
            return boardRepository.deleteByUuid(uuid) > 0;
        } catch (DataIntegrityViolationException exception) {
            if (exception.getMostSpecificCause() instanceof SQLException sql
                && sql.getErrorCode() == MYSQL_ROW_IS_REFERENCED) {
                throw new BoardInUseException(exception);
            }
            throw exception;
        }
    }
}
