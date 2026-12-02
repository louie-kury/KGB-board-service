package com.louiekury.board.post.application.port.in.command;

import com.louiekury.board.post.application.port.in.dto.CreatePostRequestDto;
import com.louiekury.board.post.application.port.in.dto.PostDetailResultDto;

public interface CreatePostUseCase {

    PostDetailResultDto createPost(CreatePostRequestDto request, String authorUuid);
}
