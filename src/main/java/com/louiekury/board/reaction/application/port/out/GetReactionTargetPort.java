package com.louiekury.board.reaction.application.port.out;

import com.louiekury.board.reaction.application.model.ReactionTarget;

public interface GetReactionTargetPort {

    boolean exists(ReactionTarget target, String uuid);
}
