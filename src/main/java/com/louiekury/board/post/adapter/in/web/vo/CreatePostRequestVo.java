package com.louiekury.board.post.adapter.in.web.vo;

import com.louiekury.board.common.UuidFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import org.hibernate.validator.constraints.CodePointLength;

@Getter
public class CreatePostRequestVo {
    @NotBlank
    @Pattern(regexp = UuidFormat.REGEX)
    private String boardUuid;

    @Schema(types = {"string", "null"}, format = "uuid", description = "생략하거나 null이면 카테고리 없이 등록합니다.")
    @Pattern(regexp = UuidFormat.REGEX)
    private String categoryUuid;

    @NotBlank
    @CodePointLength(max = 200)
    private String title;

    @NotBlank
    private String content;
}
