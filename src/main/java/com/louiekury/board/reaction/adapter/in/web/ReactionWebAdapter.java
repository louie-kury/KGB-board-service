package com.louiekury.board.reaction.adapter.in.web;

import com.louiekury.board.global.web.response.ApiResponse;
import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.reaction.application.model.ReactionReceipt;
import com.louiekury.board.reaction.application.model.ReactionTarget;
import com.louiekury.board.reaction.application.updatereaction.UpdateReactionUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReactionWebAdapter {
    private final UpdateReactionUseCase reactions;

    public ApiResponse<ReactionReceipt> updateReaction(ReactionTarget target, String id, AuthorResult author,
            boolean liked, String key) {
        return ApiResponse.success(reactions.updateReaction(target, id, author, liked, key));
    }
}
