package com.louiekury.board.comment;

import com.louiekury.board.global.web.response.ApiResponse;
import com.louiekury.board.post.adapter.in.web.PostAuthenticationInterceptor;
import com.louiekury.board.post.application.model.AuthorResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CommentController {
    private final CommentService comments;
    private static final String AUTHOR = PostAuthenticationInterceptor.AUTHOR_ATTRIBUTE;
    record Create(@NotBlank String content, String parentCommentId) {}
    record Edit(@NotBlank String content) {}

    @PostMapping("/posts/{postId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<?> create(@PathVariable String postId, @Valid @RequestBody Create request,
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @RequestAttribute(AUTHOR) AuthorResult author) {
        return ApiResponse.success(comments.create(postId, request.parentCommentId(), request.content(), key, author));
    }

    @GetMapping("/posts/{postId}/comments")
    public ApiResponse<?> roots(@PathVariable String postId, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, @RequestAttribute(value = AUTHOR, required = false) AuthorResult viewer) {
        return ApiResponse.success(comments.page(postId, null, page, size, viewer));
    }

    @GetMapping("/comments/{id}/replies")
    public ApiResponse<?> replies(@PathVariable String id, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, @RequestAttribute(AUTHOR) AuthorResult viewer) {
        return ApiResponse.success(comments.page(null, id, page, size, viewer));
    }

    @PatchMapping("/comments/{id}")
    public ApiResponse<?> update(@PathVariable String id, @Valid @RequestBody Edit request,
            @RequestAttribute(AUTHOR) AuthorResult author) {
        return ApiResponse.success(comments.update(id, request.content(), author));
    }

    @DeleteMapping("/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id, @RequestAttribute(AUTHOR) AuthorResult author) {
        comments.delete(id, author);
    }
}
