package com.louiekury.board.post.application.port.in.command;

import com.louiekury.board.post.application.port.in.dto.CreatePostRequestDto;
import com.louiekury.board.post.application.port.in.dto.CreatePostResponseDto;

public interface CreatePostUseCase {

    CreatePostResponseDto createPost(CreatePostRequestDto createPostRequestDto);
}
