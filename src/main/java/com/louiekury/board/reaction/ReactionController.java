package com.louiekury.board.reaction;

import com.louiekury.board.global.web.response.ApiResponse;
import com.louiekury.board.post.adapter.in.web.PostAuthenticationInterceptor;
import com.louiekury.board.post.application.model.AuthorResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@ResponseStatus(org.springframework.http.HttpStatus.ACCEPTED)
@RequiredArgsConstructor
public class ReactionController {
    private final ReactionService reactions;
    private static final String AUTHOR = PostAuthenticationInterceptor.AUTHOR_ATTRIBUTE;

    @PutMapping("/posts/{id}/like")
    public ApiResponse<?> likePost(@PathVariable String id, @RequestAttribute(AUTHOR) AuthorResult author,
            @RequestHeader(value="Idempotency-Key", required=false) String key) {
        return ApiResponse.success(reactions.set(ReactionService.Target.POST, id, author, true, key));
    }

    @DeleteMapping("/posts/{id}/like")
    public ApiResponse<?> unlikePost(@PathVariable String id, @RequestAttribute(AUTHOR) AuthorResult author,
            @RequestHeader(value="Idempotency-Key", required=false) String key) {
        return ApiResponse.success(reactions.set(ReactionService.Target.POST, id, author, false, key));
    }

    @PutMapping("/comments/{id}/like")
    public ApiResponse<?> likeComment(@PathVariable String id, @RequestAttribute(AUTHOR) AuthorResult author,
            @RequestHeader(value="Idempotency-Key", required=false) String key) {
        return ApiResponse.success(reactions.set(ReactionService.Target.COMMENT, id, author, true, key));
    }

    @DeleteMapping("/comments/{id}/like")
    public ApiResponse<?> unlikeComment(@PathVariable String id, @RequestAttribute(AUTHOR) AuthorResult author,
            @RequestHeader(value="Idempotency-Key", required=false) String key) {
        return ApiResponse.success(reactions.set(ReactionService.Target.COMMENT, id, author, false, key));
    }
}
