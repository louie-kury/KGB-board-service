package com.louiekury.board.reaction.application.port.out;

import com.louiekury.board.reaction.application.model.ReactionCommand;
import java.util.List;

public interface ApplyReactionBatchPort {

    List<ReactionCommand> createRequests(List<ReactionCommand> commands);

    void updateReactions(List<ReactionCommand> latest);
}
