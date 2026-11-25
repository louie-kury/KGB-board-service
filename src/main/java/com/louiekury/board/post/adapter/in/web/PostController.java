package com.louiekury.board.post.adapter.in.web;

import com.louiekury.board.global.web.response.ApiResponse;
import com.louiekury.board.post.adapter.in.web.dto.request.CreatePostRequestDto;
import com.louiekury.board.post.adapter.in.web.dto.response.PostResponseDto;
import com.louiekury.board.post.application.model.AuthorResult;
import jakarta.validation.Valid;
import tools.jackson.databind.JsonNode;
import com.louiekury.board.post.adapter.out.persistence.PostCrudRepository;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostWebAdapter postWebAdapter;

    private final PostCrudRepository posts;

    @GetMapping
    public ApiResponse<?> list(@RequestParam(required = false) String boardId,
            @RequestParam(required = false) String categoryId, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestAttribute(value = PostAuthenticationInterceptor.AUTHOR_ATTRIBUTE, required = false) AuthorResult viewer) {
        return ApiResponse.success(posts.list(boardId, categoryId, page, size, viewer));
    }

    @GetMapping("/{id}")
    public ApiResponse<?> detail(@PathVariable String id,
            @RequestAttribute(value = PostAuthenticationInterceptor.AUTHOR_ATTRIBUTE, required = false) AuthorResult viewer) {
        return ApiResponse.success(posts.detail(id, viewer));
    }

    @PatchMapping("/{id}")
    public ApiResponse<?> update(@PathVariable String id,
            @RequestAttribute(PostAuthenticationInterceptor.AUTHOR_ATTRIBUTE) AuthorResult author,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization, @RequestBody JsonNode patch) {
        return ApiResponse.success(posts.update(id, author, authorization, patch));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id,
            @RequestAttribute(PostAuthenticationInterceptor.AUTHOR_ATTRIBUTE) AuthorResult author) {
        posts.delete(id, author);
        return ResponseEntity.noContent().build();
    }

    @PostMapping
    public ResponseEntity<ApiResponse<PostResponseDto>> createPost(
            @RequestAttribute(PostAuthenticationInterceptor.AUTHOR_ATTRIBUTE) AuthorResult author,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @Valid @RequestBody CreatePostRequestDto request) {
        return postWebAdapter.createPost(author, authorization, key, request);
    }
}
