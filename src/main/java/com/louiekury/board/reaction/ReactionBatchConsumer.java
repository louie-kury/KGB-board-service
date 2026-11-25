package com.louiekury.board.reaction;

import com.louiekury.board.reaction.ReactionService.Command;
import com.louiekury.board.reaction.ReactionService.Target;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class ReactionBatchConsumer {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    private record Request(String reaction, String requestId) {}
    private record Destination(Target target, String uuid) {}

    @KafkaListener(id="reaction-batch", groupId="${board.reactions.group:kgb-board-reactions-v1}",
        topics="${board.reactions.topic:kgb-board.reactions.v1}", batch="true")
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public void consume(List<ConsumerRecord<String,String>> records) {
        Map<Request,Command> distinct = new LinkedHashMap<>();
        for (var record : records) {
            Command command = json.readValue(record.value(),Command.class);
            if (!command.key().equals(record.key())) throw new IllegalArgumentException("Unexpected reaction key");
            distinct.putIfAbsent(new Request(command.key(),command.requestId()),command);
        }
        String batch = UUID.randomUUID().toString();
        jdbc.batchUpdate("""
            INSERT INTO reaction_request(reaction_key,request_id,batch_id) VALUES (?,?,?)
            ON DUPLICATE KEY UPDATE batch_id=reaction_request.batch_id
            """, distinct.keySet().stream().map(r -> new Object[]{r.reaction,r.requestId,batch}).toList());
        var fresh = new HashSet<>(jdbc.query("SELECT reaction_key,request_id FROM reaction_request WHERE batch_id=?",
            (rs,i) -> new Request(rs.getString(1),rs.getString(2)),batch));
        Map<String,Command> latest = new LinkedHashMap<>();
        distinct.forEach((request,command) -> {
            if (fresh.contains(request)) latest.put(command.key(),command);
        });

        // Validate each distinct target once and hold its visibility through commit.
        Map<Destination,Optional<Long>> ids = new HashMap<>();
        for (Target target : Target.values()) {
            List<Object[]> additions = new ArrayList<>();
            List<Object[]> removals = new ArrayList<>();
            for (Command command : latest.values()) {
                if (command.target() != target) continue;
                var id = ids.computeIfAbsent(new Destination(target,command.uuid()), dest ->
                    jdbc.queryForList(target.visible + " FOR SHARE",Long.class,dest.uuid).stream().findFirst());
                if (id.isEmpty()) continue;
                if (command.liked()) additions.add(new Object[]{id.get(),command.memberId(),command.actorRole()});
                else removals.add(new Object[]{id.get(),command.memberId()});
            }
            if (!additions.isEmpty()) jdbc.batchUpdate("INSERT INTO " + target.table + " (" + target.foreignKey
                + ",actor_uuid,actor_role,created_at) VALUES (?,?,?,UTC_TIMESTAMP()) ON DUPLICATE KEY UPDATE id=id", additions);
            if (!removals.isEmpty()) jdbc.batchUpdate("DELETE FROM " + target.table + " WHERE " + target.foreignKey
                + "=? AND actor_uuid=?", removals);
        }
    }
}
