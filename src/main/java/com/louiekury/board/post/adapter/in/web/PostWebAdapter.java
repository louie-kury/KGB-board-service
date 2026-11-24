package com.louiekury.board.post.adapter.in.web;

import com.louiekury.board.global.web.response.ApiResponse;
import com.louiekury.board.post.adapter.in.web.dto.request.CreatePostRequestDto;
import com.louiekury.board.post.adapter.in.web.dto.response.PostResponseDto;
import com.louiekury.board.post.application.createpost.CreatePostCommand;
import com.louiekury.board.post.application.createpost.CreatePostUseCase;
import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.post.application.model.PostResult;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PostWebAdapter {

    private final CreatePostUseCase createPostUseCase;

    public ResponseEntity<ApiResponse<PostResponseDto>> createPost(AuthorResult author, String authorization, String key, CreatePostRequestDto request) {
        CreatePostCommand command = CreatePostCommand.of(author, key, request.getBoardId(), request.getCategoryId(),
            request.getTitle(), request.getContent(), request.getMediaIds());
        PostResult result = createPostUseCase.createPost(command, authorization);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(PostResponseDto.from(result)));
    }
}
