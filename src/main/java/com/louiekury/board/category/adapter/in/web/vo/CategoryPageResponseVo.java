package com.louiekury.board.category.adapter.in.web.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.Value;

@Value
public class CategoryPageResponseVo {

    @JsonProperty("content")
    List<GetCategoryResponseVo> getCategoryResponseVoList;
    int page;
    int size;
    long totalElements;
    int totalPages;
    boolean hasNext;
}
