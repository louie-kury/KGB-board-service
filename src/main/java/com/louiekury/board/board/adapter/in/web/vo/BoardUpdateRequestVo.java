package com.louiekury.board.board.adapter.in.web.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class BoardUpdateRequestVo {

    @NotBlank
    @Size(max = 100)
    private String name;
}
