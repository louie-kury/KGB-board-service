package com.louiekury.board.reaction;

import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
public class ReactionService {
    enum Target {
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

    record Receipt(String requestId, boolean requestedLiked) {}
    record Command(Target target, String uuid, String memberId, String actorRole, String requestId, boolean liked) {
        String key() { return target + ":" + uuid + ":" + memberId; }
    }

    private final JdbcTemplate jdbc;
    private final KafkaTemplate<String,String> kafka;
    private final ObjectMapper json;
    private final String topic;

    ReactionService(JdbcTemplate jdbc, KafkaTemplate<String,String> kafka, ObjectMapper json,
                    @Value("${board.reactions.topic:kgb-board.reactions.v1}") String topic) {
        this.jdbc = jdbc;
        this.kafka = kafka;
        this.json = json;
        this.topic = topic;
    }

    public Receipt set(Target target, String uuid, AuthorResult actor, boolean liked, String key) {
        String requestId = key == null ? UUID.randomUUID().toString() : key;
        if (requestId.isBlank() || requestId.length() > 128 || !requestId.chars().allMatch(c -> c >= 33 && c <= 126))
            throw new BusinessException(ErrorCode.VALIDATION_ERROR);
        if (jdbc.queryForList(target.visible, Long.class, uuid).isEmpty())
            throw new BusinessException(ErrorCode.NOT_FOUND);
        var command = new Command(target,uuid,actor.getMemberId(),actor.getActorRole(),requestId,liked);
        try {
            kafka.send(topic,command.key(),json.writeValueAsString(command)).get(10,TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.REACTION_UNAVAILABLE);
        } catch (ExecutionException | TimeoutException | org.springframework.kafka.KafkaException
                 | org.apache.kafka.common.KafkaException ex) {
            throw new BusinessException(ErrorCode.REACTION_UNAVAILABLE);
        }
        return new Receipt(requestId,liked);
    }
}
