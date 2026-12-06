package com.louiekury.board.post.application.port.out;

import com.louiekury.board.post.application.port.in.dto.PostDetailResultDto;
import com.louiekury.board.post.application.port.in.dto.UpdatePostRequestDto;
import com.louiekury.board.post.domain.model.PostDomain;

public interface PostRepositoryPort {

    PostDetailResultDto save(PostDomain post);

    PostDetailResultDto update(String postUuid, String authorUuid, UpdatePostRequestDto request);

    void delete(String postUuid, String authorUuid);
}
