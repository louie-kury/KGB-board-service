package com.louiekury.board.board.adapter.out.mysql;

import com.louiekury.board.board.adapter.out.mysql.mapper.BoardEntityMapper;
import com.louiekury.board.board.adapter.out.mysql.repository.BoardRepository;
import com.louiekury.board.board.application.port.out.BoardQueryPort;
import com.louiekury.board.board.application.port.out.BoardRepositoryPort;
import com.louiekury.board.board.domain.exception.BoardInUseException;
import com.louiekury.board.board.domain.exception.BoardNameAlreadyExistsException;
import com.louiekury.board.board.domain.model.BoardDomain;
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
    public boolean existsByUuid(String boardUuid) {
        return boardRepository.existsByUuid(boardUuid);
    }

    @Override
    public void save(BoardDomain boardDomain) {
        try {
            boardRepository.saveAndFlush(boardEntityMapper.toBoard(boardDomain));
        } catch (DataIntegrityViolationException dataIntegrityViolationException) {
            throw translateNameConflict(dataIntegrityViolationException);
        }
    }

    @Override
    public boolean existsByName(String name) {
        return boardRepository.existsByName(name);
    }

    @Override
    public Optional<BoardDomain> updateName(String boardUuid, String name) {
        try {
            return boardRepository.findByUuid(boardUuid).map(boardEntity -> {
                boardEntity.updateName(name);
                boardRepository.flush();
                return boardEntityMapper.toDomain(boardEntity);
            });
        } catch (DataIntegrityViolationException dataIntegrityViolationException) {
            throw translateNameConflict(dataIntegrityViolationException);
        }
    }

    private RuntimeException translateNameConflict(DataIntegrityViolationException dataIntegrityViolationException) {
        if (dataIntegrityViolationException.getCause() instanceof ConstraintViolationException constraintViolationException) {
            String constraintName = constraintViolationException.getConstraintName();
            if ("board.uk_board_name".equals(constraintName) || "uk_board_name".equals(constraintName)) {
                return new BoardNameAlreadyExistsException(dataIntegrityViolationException);
            }
        }
        return dataIntegrityViolationException;
    }

    @Override
    public boolean deleteByUuid(String boardUuid) {
        try {
            return boardRepository.deleteByUuid(boardUuid) > 0;
        } catch (DataIntegrityViolationException dataIntegrityViolationException) {
            if (dataIntegrityViolationException.getCause() instanceof ConstraintViolationException constraintViolationException
                && constraintViolationException.getErrorCode() == MYSQL_ROW_IS_REFERENCED) {
                throw new BoardInUseException(dataIntegrityViolationException);
            }
            throw dataIntegrityViolationException;
        }
    }
}
