package com.louiekury.board.post.application.port.in.query;

import com.louiekury.board.post.application.port.in.dto.GetPostsRequestDto;
import com.louiekury.board.post.application.port.in.dto.PostResponseDto;
import org.springframework.data.domain.Page;

public interface GetPostsUseCase {

    Page<PostResponseDto> getPosts(GetPostsRequestDto getPostsRequestDto);
}
