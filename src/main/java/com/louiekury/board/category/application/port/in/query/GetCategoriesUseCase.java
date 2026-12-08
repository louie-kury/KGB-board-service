package com.louiekury.board.category.application.port.in.query;

import com.louiekury.board.category.application.port.in.dto.GetCategoriesRequestDto;
import com.louiekury.board.category.application.port.in.dto.GetCategoryResponseDto;
import org.springframework.data.domain.Page;

public interface GetCategoriesUseCase {

    Page<GetCategoryResponseDto> getCategories(GetCategoriesRequestDto getCategoriesRequestDto);
}
