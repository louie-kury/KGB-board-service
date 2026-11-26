package com.louiekury.board.reaction.application.port.out;

import com.louiekury.board.reaction.application.model.ReactionCommand;

public interface PublishReactionPort {

    void publish(ReactionCommand command);
}
