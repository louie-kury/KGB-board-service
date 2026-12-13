package com.louiekury.board.post.application.port.out;

import com.louiekury.board.post.application.port.in.dto.PostResponseDto;
import com.louiekury.board.post.application.port.in.dto.UpdatePostRequestDto;
import com.louiekury.board.post.domain.model.PostDomain;

public interface PostRepositoryPort {

    PostResponseDto save(PostDomain postDomain);

    PostResponseDto update(String postUuid, String authorUuid, UpdatePostRequestDto updatePostRequestDto);

    void lockForImageAttachment(String postUuid, String authorUuid);

    void delete(String postUuid, String authorUuid);
}
