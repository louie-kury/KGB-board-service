package com.louiekury.board.post.application.port.in.command;

import com.louiekury.board.post.application.port.in.dto.PostResponseDto;
import com.louiekury.board.post.application.port.in.dto.UpdatePostRequestDto;

public interface UpdatePostUseCase {

    PostResponseDto updatePost(String postUuid, UpdatePostRequestDto updatePostRequestDto, String authorUuid);
}
