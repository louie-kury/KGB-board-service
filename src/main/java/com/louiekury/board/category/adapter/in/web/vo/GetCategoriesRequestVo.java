package com.louiekury.board.category.adapter.in.web.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GetCategoriesRequestVo {

    @Min(0)
    @Schema(defaultValue = "0", minimum = "0", description = "0부터 시작하는 페이지 번호")
    private int page;

    @Schema(description = "카테고리 이름에 포함된 검색어")
    private String q;
}
