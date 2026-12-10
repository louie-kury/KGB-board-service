package com.louiekury.board.board.application.service.query;

import com.louiekury.board.board.application.port.in.dto.GetBoardCategoriesCommand;
import com.louiekury.board.board.application.port.in.query.GetBoardCategoriesUseCase;
import com.louiekury.board.board.application.port.out.BoardQueryPort;
import com.louiekury.board.board.domain.exception.BoardNotFoundException;
import com.louiekury.board.category.application.port.in.dto.GetCategoryResponseDto;
import com.louiekury.board.category.application.port.out.CategoryQueryPort;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetBoardCategoriesService implements GetBoardCategoriesUseCase {

    private final BoardQueryPort boardQueryPort;
    private final CategoryQueryPort categoryQueryPort;

    public GetBoardCategoriesService(BoardQueryPort boardQueryPort, CategoryQueryPort categoryQueryPort) {
        this.boardQueryPort = boardQueryPort;
        this.categoryQueryPort = categoryQueryPort;
    }

    @Override
    @Transactional(readOnly = true)
    public List<GetCategoryResponseDto> getBoardCategories(GetBoardCategoriesCommand getBoardCategoriesCommand) {
        if (!boardQueryPort.existsByUuid(getBoardCategoriesCommand.getBoardUuid().toString())) {
            throw new BoardNotFoundException();
        }
        return categoryQueryPort.findAllByOrderByNameAsc();
    }
}
