package com.louiekury.board.post.adapter.in.web.vo;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.louiekury.board.common.UuidFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.CodePointLength;

@Getter
@NoArgsConstructor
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

    @JsonAlias("mediaIds")
    @Schema(hidden = true)
    @Size(max = 0, message = "첨부 없는 게시글만 작성할 수 있습니다.")
    private List<String> mediaUuids;
}
