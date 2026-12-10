package com.louiekury.board.category.adapter.in.web.vo;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import org.hibernate.validator.constraints.CodePointLength;

@Getter
public class UpdateCategoryRequestVo {

    @NotBlank
    @CodePointLength(max = 100)
    private String name;
}
