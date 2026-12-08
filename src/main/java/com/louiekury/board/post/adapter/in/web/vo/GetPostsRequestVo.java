package com.louiekury.board.post.adapter.in.web.vo;

import com.louiekury.board.common.UuidFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GetPostsRequestVo {

    @NotBlank
    @Pattern(regexp = UuidFormat.REGEX)
    private String boardUuid;

    @Pattern(regexp = UuidFormat.REGEX)
    private String categoryUuid;

    @Pattern(regexp = UuidFormat.REGEX)
    private String authorUuid;

    @Schema(description = "본문 또는 작성자 닉네임에 포함된 검색어")
    private String q;
    @Schema(defaultValue = "0", minimum = "0")
    private int page;
    @Schema(defaultValue = "20", minimum = "1", maximum = "100")
    private int size = 20;
    @Schema(defaultValue = "latest", allowableValues = {"latest", "popular"})
    private String sort = "latest";
}
