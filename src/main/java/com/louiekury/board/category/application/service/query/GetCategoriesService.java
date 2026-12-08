package com.louiekury.board.category.application.service.query;

import com.louiekury.board.category.application.port.in.dto.GetCategoriesRequestDto;
import com.louiekury.board.category.application.port.in.dto.GetCategoryResponseDto;
import com.louiekury.board.category.application.port.in.query.GetCategoriesUseCase;
import com.louiekury.board.category.application.port.out.CategoryQueryPort;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetCategoriesService implements GetCategoriesUseCase {

    private static final int PAGE_SIZE = 20;

    private final CategoryQueryPort categoryQueryPort;

    public GetCategoriesService(CategoryQueryPort categoryQueryPort) {
        this.categoryQueryPort = categoryQueryPort;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<GetCategoryResponseDto> getCategories(GetCategoriesRequestDto getCategoriesRequestDto) {
        String keyword = getCategoriesRequestDto.getKeyword();
        return categoryQueryPort.findCategories(keyword == null ? "" : keyword.strip(),
                PageRequest.of(getCategoriesRequestDto.getPage(), PAGE_SIZE));
    }
}
