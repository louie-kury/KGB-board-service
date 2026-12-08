package com.louiekury.board.post.adapter.in.web.vo;

import com.louiekury.board.common.UuidFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import org.hibernate.validator.constraints.CodePointLength;

@Getter
public class CreatePostRequestVo {
    @NotBlank
    @Pattern(regexp = UuidFormat.REGEX)
    private String boardUuid;

    @NotBlank
    @Pattern(regexp = UuidFormat.REGEX)
    private String categoryUuid;

    @NotBlank
    @CodePointLength(max = 200)
    private String title;

    @NotBlank
    private String content;
}
