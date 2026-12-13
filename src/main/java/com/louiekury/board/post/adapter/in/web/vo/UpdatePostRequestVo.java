package com.louiekury.board.post.adapter.in.web.vo;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.louiekury.board.common.UuidFormat;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;

@Getter
public class UpdatePostRequestVo {

    @JsonSetter(nulls = Nulls.FAIL)
    private String title;

    @JsonSetter(nulls = Nulls.FAIL)
    private String content;

    @JsonSetter(nulls = Nulls.FAIL)
    @Size(max = 5)
    private List<@NotNull @Pattern(regexp = UuidFormat.REGEX) String> mediaIds;
}
