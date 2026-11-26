package com.louiekury.board.reaction.application.applyreactionbatch;

import com.louiekury.board.reaction.application.model.ReactionCommand;
import com.louiekury.board.reaction.application.port.out.ApplyReactionBatchPort;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ApplyReactionBatchService implements ApplyReactionBatchUseCase {
    private final ApplyReactionBatchPort persistence;

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void apply(List<ReactionCommand> commands) {
        // 같은 요청 ID가 재전송되면 첫 명령만 남긴다. 서로 다른 요청의 도착 순서는 유지해야 한다.
        Map<List<String>, ReactionCommand> distinct = new LinkedHashMap<>();
        for (ReactionCommand command : commands) {
            distinct.putIfAbsent(List.of(command.key(), command.getRequestId()), command);
        }
        // 이미 처리한 요청을 제외한 뒤, 같은 회원·대상의 좋아요와 취소 중 마지막 상태만 반영한다.
        Map<String, ReactionCommand> latest = new LinkedHashMap<>();
        for (ReactionCommand command : persistence.createRequests(List.copyOf(distinct.values()))) {
            latest.put(command.key(), command);
        }
        persistence.updateReactions(List.copyOf(latest.values()));
    }
}
