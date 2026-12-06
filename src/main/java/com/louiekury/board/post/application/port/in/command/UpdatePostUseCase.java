package com.louiekury.board.post.application.port.in.command;

import com.louiekury.board.post.application.port.in.dto.PostDetailResultDto;
import com.louiekury.board.post.application.port.in.dto.UpdatePostRequestDto;

public interface UpdatePostUseCase {

    PostDetailResultDto updatePost(String postUuid, UpdatePostRequestDto request, String authorUuid);
}
