package com.louiekury.board.reaction.adapter.in.web;

import com.louiekury.board.global.web.auth.BoardAuthenticationInterceptor;
import com.louiekury.board.global.web.response.ApiResponse;
import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.reaction.application.model.ReactionTarget;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@ResponseStatus(org.springframework.http.HttpStatus.ACCEPTED)
@RequiredArgsConstructor
public class ReactionController {
    private final ReactionWebAdapter reactions;
    private static final String AUTHOR = BoardAuthenticationInterceptor.AUTHOR_ATTRIBUTE;

    @PutMapping("/posts/{id}/like")
    public ApiResponse<?> likePost(@PathVariable String id, @RequestAttribute(AUTHOR) AuthorResult author,
            @RequestHeader(value="Idempotency-Key", required = false) String key) {
        return reactions.updateReaction(ReactionTarget.POST, id, author, true, key);
    }

    @DeleteMapping("/posts/{id}/like")
    public ApiResponse<?> unlikePost(@PathVariable String id, @RequestAttribute(AUTHOR) AuthorResult author,
            @RequestHeader(value="Idempotency-Key", required = false) String key) {
        return reactions.updateReaction(ReactionTarget.POST, id, author, false, key);
    }

    @PutMapping("/comments/{id}/like")
    public ApiResponse<?> likeComment(@PathVariable String id, @RequestAttribute(AUTHOR) AuthorResult author,
            @RequestHeader(value="Idempotency-Key", required = false) String key) {
        return reactions.updateReaction(ReactionTarget.COMMENT, id, author, true, key);
    }

    @DeleteMapping("/comments/{id}/like")
    public ApiResponse<?> unlikeComment(@PathVariable String id, @RequestAttribute(AUTHOR) AuthorResult author,
            @RequestHeader(value="Idempotency-Key", required = false) String key) {
        return reactions.updateReaction(ReactionTarget.COMMENT, id, author, false, key);
    }
}
