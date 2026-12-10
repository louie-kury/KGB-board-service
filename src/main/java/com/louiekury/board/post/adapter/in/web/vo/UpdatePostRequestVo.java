package com.louiekury.board.post.adapter.in.web.vo;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import lombok.Getter;

@Getter
public class UpdatePostRequestVo {

    @JsonSetter(nulls = Nulls.FAIL)
    private String title;

    @JsonSetter(nulls = Nulls.FAIL)
    private String content;
}
