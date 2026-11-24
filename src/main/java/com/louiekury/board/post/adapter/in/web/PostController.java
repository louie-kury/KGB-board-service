package com.louiekury.board.post.adapter.in.web;

import com.louiekury.board.global.web.response.ApiResponse;
import com.louiekury.board.post.adapter.in.web.dto.request.CreatePostRequestDto;
import com.louiekury.board.post.adapter.in.web.dto.response.PostResponseDto;
import com.louiekury.board.post.application.model.AuthorResult;
import jakarta.validation.Valid;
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

    @PostMapping
    public ResponseEntity<ApiResponse<PostResponseDto>> createPost(
            @RequestAttribute(PostAuthenticationInterceptor.AUTHOR_ATTRIBUTE) AuthorResult author,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @Valid @RequestBody CreatePostRequestDto request) {
        return postWebAdapter.createPost(author, authorization, key, request);
    }
}
