package com.louiekury.board.reaction.application.applyreactionbatch;

import com.louiekury.board.reaction.application.model.ReactionCommand;
import java.util.List;

public interface ApplyReactionBatchUseCase {

    void apply(List<ReactionCommand> commands);
}
