package com.louiekury.board.post.application.port.out;

import com.louiekury.board.post.application.port.in.dto.PostDetailResultDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PostQueryPort {

    Page<PostDetailResultDto> findPosts(String boardUuid, String categoryUuid, Pageable page);

    PostDetailResultDto findPost(String postUuid);
}
