package com.louiekury.board.post.application.port.in.query;

import com.louiekury.board.post.application.port.in.dto.PostResponseDto;

public interface GetPostUseCase {

    PostResponseDto getPost(String postUuid, String accountUuid);
}
