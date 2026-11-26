package com.louiekury.board.post.adapter.in.web;

import com.louiekury.board.global.web.response.ApiResponse;
import com.louiekury.board.post.adapter.in.web.dto.request.CreatePostRequestDto;
import com.louiekury.board.post.adapter.in.web.dto.request.UpdatePostRequestDto;
import com.louiekury.board.post.adapter.in.web.dto.response.PostDetailResponseDto;
import com.louiekury.board.post.adapter.in.web.dto.response.PostPageResponseDto;
import com.louiekury.board.post.adapter.in.web.dto.response.PostResponseDto;
import com.louiekury.board.post.application.createpost.CreatePostCommand;
import com.louiekury.board.post.application.createpost.CreatePostUseCase;
import com.louiekury.board.post.application.deletepost.DeletePostUseCase;
import com.louiekury.board.post.application.getpost.GetPostUseCase;
import com.louiekury.board.post.application.getposts.GetPostsUseCase;
import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.post.application.model.PostResult;
import com.louiekury.board.post.application.updatepost.UpdatePostUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
@RequiredArgsConstructor
public class PostWebAdapter {
    private final DeletePostUseCase deletePostUseCase;
    private final UpdatePostUseCase updatePostUseCase;
    private final GetPostUseCase getPostUseCase;
    private final GetPostsUseCase getPostsUseCase;

    private final CreatePostUseCase createPostUseCase;

    public ResponseEntity<ApiResponse<PostResponseDto>> createPost(AuthorResult author, String authorization, String key, CreatePostRequestDto request) {
        CreatePostCommand command = CreatePostCommand.of(author, key, request.getBoardId(), request.getCategoryId(),
            request.getTitle(), request.getContent(), request.getMediaIds());
        PostResult result = createPostUseCase.createPost(command, authorization);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(PostResponseDto.from(result)));
    }

    public ApiResponse<PostPageResponseDto> getPosts(String boardId, String categoryId, int page, int size, AuthorResult viewer) {
        return ApiResponse.success(PostPageResponseDto.from(getPostsUseCase.getPosts(boardId, categoryId, page, size, viewer)));
    }

    public ApiResponse<PostDetailResponseDto> getPost(String id, AuthorResult viewer) {
        return ApiResponse.success(PostDetailResponseDto.from(getPostUseCase.getPost(id, viewer)));
    }

    public ApiResponse<PostDetailResponseDto> peekPost(String id, AuthorResult viewer) {
        return ApiResponse.success(PostDetailResponseDto.from(getPostUseCase.peekPost(id, viewer)));
    }

    public ApiResponse<PostDetailResponseDto> updatePost(String id, AuthorResult author, String authorization, JsonNode patch) {
        return ApiResponse.success(PostDetailResponseDto.from(updatePostUseCase.updatePost(id, author, authorization, UpdatePostRequestDto.toCommand(patch))));
    }

    public ResponseEntity<Void> deletePost(String id, AuthorResult author) {
        deletePostUseCase.deletePost(id, author);
        return ResponseEntity.noContent().build();
    }
}
