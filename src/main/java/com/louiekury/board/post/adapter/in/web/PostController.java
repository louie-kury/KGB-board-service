package com.louiekury.board.post.adapter.in.web;

import com.louiekury.board.global.web.auth.BoardAuthenticationInterceptor;
import com.louiekury.board.global.web.response.ApiResponse;
import com.louiekury.board.post.adapter.in.web.dto.request.CreatePostRequestDto;
import com.louiekury.board.post.adapter.in.web.dto.response.PostDetailResponseDto;
import com.louiekury.board.post.adapter.in.web.dto.response.PostPageResponseDto;
import com.louiekury.board.post.adapter.in.web.dto.response.PostResponseDto;
import com.louiekury.board.post.application.model.AuthorResult;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostWebAdapter postWebAdapter;

    @GetMapping
    public ApiResponse<PostPageResponseDto> getPosts(@RequestParam(required = false) String boardId,
            @RequestParam(required = false) String categoryId, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestAttribute(value = BoardAuthenticationInterceptor.AUTHOR_ATTRIBUTE, required = false) AuthorResult viewer) {
        return postWebAdapter.getPosts(boardId, categoryId, page, size, viewer);
    }

    @GetMapping("/{id}")
    public ApiResponse<PostDetailResponseDto> getPost(@PathVariable String id,
            @RequestAttribute(value = BoardAuthenticationInterceptor.AUTHOR_ATTRIBUTE, required = false) AuthorResult viewer) {
        return postWebAdapter.getPost(id, viewer);
    }

    @RequestMapping(path = "/{id}", method = RequestMethod.HEAD)
    public ApiResponse<PostDetailResponseDto> headPost(@PathVariable String id,
            @RequestAttribute(value = BoardAuthenticationInterceptor.AUTHOR_ATTRIBUTE, required = false) AuthorResult viewer) {
        return postWebAdapter.peekPost(id, viewer);
    }

    @PatchMapping("/{id}")
    public ApiResponse<PostDetailResponseDto> updatePost(@PathVariable String id,
            @RequestAttribute(BoardAuthenticationInterceptor.AUTHOR_ATTRIBUTE) AuthorResult author,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization, @RequestBody JsonNode patch) {
        return postWebAdapter.updatePost(id, author, authorization, patch);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePost(@PathVariable String id,
            @RequestAttribute(BoardAuthenticationInterceptor.AUTHOR_ATTRIBUTE) AuthorResult author) {
        return postWebAdapter.deletePost(id, author);
    }

    @PostMapping
    public ResponseEntity<ApiResponse<PostResponseDto>> createPost(
            @RequestAttribute(BoardAuthenticationInterceptor.AUTHOR_ATTRIBUTE) AuthorResult author,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @Valid @RequestBody CreatePostRequestDto request) {
        return postWebAdapter.createPost(author, authorization, key, request);
    }
}
