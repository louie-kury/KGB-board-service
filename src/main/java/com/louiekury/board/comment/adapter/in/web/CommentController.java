package com.louiekury.board.comment.adapter.in.web;

import com.louiekury.board.comment.adapter.in.web.dto.request.CreateCommentRequestDto;
import com.louiekury.board.comment.adapter.in.web.dto.request.UpdateCommentRequestDto;
import com.louiekury.board.global.web.auth.BoardAuthenticationInterceptor;
import com.louiekury.board.comment.adapter.in.web.dto.response.CommentPageResponseDto;
import com.louiekury.board.comment.adapter.in.web.dto.response.CommentResponseDto;
import com.louiekury.board.global.web.response.ApiResponse;
import com.louiekury.board.post.application.model.AuthorResult;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CommentController {
    private final CommentWebAdapter comments;
    private static final String AUTHOR = BoardAuthenticationInterceptor.AUTHOR_ATTRIBUTE;

    @PostMapping("/posts/{postId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CommentResponseDto> createComment(@PathVariable String postId, @Valid @RequestBody CreateCommentRequestDto request,
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @RequestAttribute(AUTHOR) AuthorResult author) {
        return comments.createComment(postId, request, key, author);
    }

    @GetMapping("/posts/{postId}/comments")
    public ApiResponse<CommentPageResponseDto> getComments(@PathVariable String postId, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, @RequestAttribute(value = AUTHOR, required = false) AuthorResult viewer) {
        return comments.getComments(postId, page, size, viewer);
    }

    @GetMapping("/comments/{id}/replies")
    public ApiResponse<CommentPageResponseDto> getReplies(@PathVariable String id, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, @RequestAttribute(AUTHOR) AuthorResult viewer) {
        return comments.getReplies(id, page, size, viewer);
    }

    @PatchMapping("/comments/{id}")
    public ApiResponse<CommentResponseDto> updateComment(@PathVariable String id, @Valid @RequestBody UpdateCommentRequestDto request,
            @RequestAttribute(AUTHOR) AuthorResult author) {
        return comments.updateComment(id, request, author);
    }

    @DeleteMapping("/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> deleteComment(@PathVariable String id, @RequestAttribute(AUTHOR) AuthorResult author) {
        return comments.deleteComment(id, author);
    }
}
