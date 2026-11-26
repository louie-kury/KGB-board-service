package com.louiekury.board.reaction.application.updatereaction;

import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.reaction.application.model.ReactionReceipt;
import com.louiekury.board.reaction.application.model.ReactionTarget;

public interface UpdateReactionUseCase {

    ReactionReceipt updateReaction(ReactionTarget target, String uuid, AuthorResult actor, boolean liked, String key);
}
