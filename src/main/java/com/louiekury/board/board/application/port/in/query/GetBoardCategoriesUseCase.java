package com.louiekury.board.board.application.port.in.query;

import com.louiekury.board.board.application.port.in.dto.GetBoardCategoriesCommand;
import com.louiekury.board.category.application.port.in.dto.GetCategoryResponseDto;
import java.util.List;

public interface GetBoardCategoriesUseCase {

    List<GetCategoryResponseDto> getBoardCategories(GetBoardCategoriesCommand getBoardCategoriesCommand);
}
