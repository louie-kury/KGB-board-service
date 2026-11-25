package com.louiekury.board.post.adapter.in.web;

import com.louiekury.board.global.web.response.ApiResponse;
import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.post.application.getpost.ReadPostUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import com.louiekury.board.shared.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class ReadPostController {

    private final ReadPostUseCase posts;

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

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> invalidFilter() {
        ErrorCode error = ErrorCode.INVALID_FILTER;
        return ResponseEntity.badRequest().body(ApiResponse.error(error.name(), error.getMessage()));
    }
}
