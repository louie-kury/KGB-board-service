package com.louiekury.board.reaction.adapter.out.persistence;

import com.louiekury.board.reaction.application.model.ReactionCommand;
import com.louiekury.board.reaction.application.model.ReactionTarget;
import com.louiekury.board.reaction.application.port.out.ApplyReactionBatchPort;
import com.louiekury.board.reaction.application.port.out.GetReactionTargetPort;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ReactionJdbcAdapter implements ApplyReactionBatchPort, GetReactionTargetPort {
    private final JdbcTemplate jdbc;

    private enum Target {
        POST("post_like", "post_id", "SELECT p.id FROM post p WHERE p.uuid=BINARY ? AND p.deleted_at IS NULL"),
        COMMENT("comment_like", "comment_id", """
            SELECT c.id FROM post_comment c JOIN post p ON p.id=c.post_id
            WHERE c.uuid=BINARY ? AND c.deleted_at IS NULL AND p.deleted_at IS NULL
            """);
        final String table;
        final String foreignKey;
        final String visible;
        Target(String table, String foreignKey, String visible) {
            this.table = table;
            this.foreignKey = foreignKey;
            this.visible = visible;
        }
    }

    @Override
    public boolean exists(ReactionTarget target, String uuid) {
        return !jdbc.queryForList(Target.valueOf(target.name()).visible, Long.class, uuid).isEmpty();
    }

    @Override
    public List<ReactionCommand> createRequests(List<ReactionCommand> commands) {
        // 중복 행은 기존 batch_id를 유지한다. 이번 batch_id로 조회하면 새로 접수한 요청만 남는다.
        String batch = UUID.randomUUID().toString();
        jdbc.batchUpdate("""
            INSERT INTO reaction_request(reaction_key,request_id,batch_id) VALUES (?,?,?)
            ON DUPLICATE KEY UPDATE batch_id=reaction_request.batch_id
            """, commands.stream().map(c -> new Object[]{c.key(), c.getRequestId(), batch}).toList());
        var fresh = new HashSet<>(jdbc.query("SELECT reaction_key,request_id FROM reaction_request WHERE batch_id=?",
            (rs, i) -> List.of(rs.getString(1), rs.getString(2)), batch));
        return commands.stream()
            .filter(command -> fresh.contains(List.of(command.key(), command.getRequestId())))
            .toList();
    }

    @Override
    public void updateReactions(List<ReactionCommand> latest) {
        // Hold each distinct target's visibility lock until the batch commits.
        for (Target target : Target.values()) {
            Map<String, Optional<Long>> ids = new HashMap<>();
            List<Object[]> additions = new ArrayList<>();
            List<Object[]> removals = new ArrayList<>();
            for (ReactionCommand command : latest) {
                if (command.getTarget() != ReactionTarget.valueOf(target.name())) {
                    continue;
                }
                var id = ids.computeIfAbsent(command.getUuid(), dest ->
                    jdbc.queryForList(target.visible + " FOR SHARE", Long.class, dest).stream().findFirst());
                if (id.isEmpty()) {
                    continue;
                }
                if (command.isLiked()) {
                    additions.add(new Object[]{id.get(), command.getMemberId(), command.getActorRole()});
                } else {
                    removals.add(new Object[]{id.get(), command.getMemberId()});
                }
            }
            if (!additions.isEmpty()) {
                jdbc.batchUpdate("INSERT INTO " + target.table + " (" + target.foreignKey
                    + ",actor_uuid,actor_role,created_at) VALUES (?,?,?,UTC_TIMESTAMP()) ON DUPLICATE KEY UPDATE id=id", additions);
            }
            if (!removals.isEmpty()) {
                jdbc.batchUpdate("DELETE FROM " + target.table + " WHERE " + target.foreignKey
                    + "=? AND actor_uuid=?", removals);
            }
        }
    }
}
