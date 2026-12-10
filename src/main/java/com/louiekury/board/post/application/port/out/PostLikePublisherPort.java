package com.louiekury.board.post.application.port.out;

import com.louiekury.board.post.application.port.in.dto.PostLikeRequestDto;

public interface PostLikePublisherPort {
    void publish(PostLikeRequestDto postLikeRequestDto);
}
