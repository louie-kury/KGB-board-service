package com.louiekury.board.post.application.port.in.command;

import com.louiekury.board.post.application.port.in.dto.PostLikeRequestDto;

public interface RequestPostLikeUseCase {
    void request(PostLikeRequestDto postLikeRequestDto);
}
