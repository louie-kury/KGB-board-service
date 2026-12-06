package com.louiekury.board.post.adapter.in.web.vo;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Null;
import java.util.List;
import lombok.Getter;

@Getter
public class UpdatePostRequestVo {

    @JsonSetter(nulls = Nulls.FAIL)
    private String title;

    @JsonSetter(nulls = Nulls.FAIL)
    private String content;

    @JsonAlias("mediaIds")
    @Schema(hidden = true)
    @Null(message = "첨부파일 변경은 지원하지 않습니다.")
    private List<String> mediaUuids;
}
