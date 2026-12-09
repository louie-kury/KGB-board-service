package com.louiekury.board.category.application.port.out;

import com.louiekury.board.category.application.port.in.dto.GetCategoryResponseDto;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CategoryQueryPort {

    Page<GetCategoryResponseDto> findCategories(String keyword, Pageable pageable);

    List<GetCategoryResponseDto> findAllByOrderByNameAsc();
}
