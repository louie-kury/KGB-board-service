package com.louiekury.board.post.application.port.in.query;

import com.louiekury.board.post.application.port.in.dto.PostDetailResultDto;

public interface GetPostUseCase {

    PostDetailResultDto getPost(String postUuid);
}
