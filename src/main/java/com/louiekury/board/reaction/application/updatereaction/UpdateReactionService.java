package com.louiekury.board.reaction.application.updatereaction;

import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.reaction.application.model.ReactionCommand;
import com.louiekury.board.reaction.application.model.ReactionReceipt;
import com.louiekury.board.reaction.application.model.ReactionTarget;
import com.louiekury.board.reaction.application.port.out.GetReactionTargetPort;
import com.louiekury.board.reaction.application.port.out.PublishReactionPort;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UpdateReactionService implements UpdateReactionUseCase {
    private final PublishReactionPort publisher;
    private final GetReactionTargetPort targets;

    @Override
    public ReactionReceipt updateReaction(ReactionTarget target, String uuid, AuthorResult actor, boolean liked, String key) {
        String requestId = key == null ? UUID.randomUUID().toString() : key;
        if (requestId.isBlank() || requestId.length() > 128 || !requestId.chars().allMatch(c -> c >= 33 && c <= 126)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR);
        }
        if (!targets.exists(target, uuid)) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        var command = ReactionCommand.of(target, uuid, actor.getMemberId(), actor.actorRole(), requestId, liked);
        publisher.publish(command);
        return ReactionReceipt.of(requestId, liked);
    }
}
