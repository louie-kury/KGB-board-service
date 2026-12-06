package com.louiekury.board.post.application.port.in.query;

import com.louiekury.board.post.application.port.in.dto.PostDetailResultDto;
import org.springframework.data.domain.Page;

public interface GetPostsUseCase {

    Page<PostDetailResultDto> getPosts(String boardUuid, String categoryUuid, int page, int size);
}
