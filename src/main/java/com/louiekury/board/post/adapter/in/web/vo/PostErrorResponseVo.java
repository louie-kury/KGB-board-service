package com.louiekury.board.post.adapter.in.web.vo;

import com.louiekury.board.common.response.BaseResponseEntity;
import lombok.Getter;

@Getter
public class PostErrorResponseVo extends BaseResponseEntity<Void> {
    private final String code;

    public PostErrorResponseVo(int status, String code, String message) {
        super(status, message, null);
        this.code = code;
    }

}
