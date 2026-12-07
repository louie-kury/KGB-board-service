package com.louiekury.board.post.application.port.out;

import com.louiekury.board.post.application.port.in.dto.PostDetailResultDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PostQueryPort {

    Page<PostDetailResultDto> findPostsByPopular(String boardUuid, Pageable page);

    Page<PostDetailResultDto> findPostsByLatest(String boardUuid, Pageable page);

    PostDetailResultDto findPost(String postUuid);
}
