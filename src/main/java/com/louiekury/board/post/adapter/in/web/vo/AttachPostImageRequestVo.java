package com.louiekury.board.post.adapter.in.web.vo;

import com.louiekury.board.common.UuidFormat;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;

@Getter
public class AttachPostImageRequestVo {

    @NotNull
    @Pattern(regexp = UuidFormat.REGEX)
    private String mediaId;
}
