package com.louiekury.board.post.application.port.out;

import com.louiekury.board.post.application.port.in.dto.GetPostsRequestDto;
import com.louiekury.board.post.application.port.in.dto.PostResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PostQueryPort {

    Page<PostResponseDto> findPosts(GetPostsRequestDto getPostsRequestDto, Pageable pageable);

    PostResponseDto findPost(String postUuid, String accountUuid);
}
