package com.louiekury.board.reaction.adapter.out.messaging;

import com.louiekury.board.reaction.application.model.ReactionCommand;
import com.louiekury.board.reaction.application.port.out.PublishReactionPort;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class ReactionKafkaPublisher implements PublishReactionPort {
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper json;
    private final String topic;

    ReactionKafkaPublisher(KafkaTemplate<String, String> kafka, ObjectMapper json,
                    @Value("${board.reactions.topic:kgb-board.reactions.v1}") String topic) {
        this.kafka = kafka;
        this.json = json;
        this.topic = topic;
    }

    @Override
    public void publish(ReactionCommand command) {
        try {
            kafka.send(topic, command.key(), json.writeValueAsString(command)).get(10, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.REACTION_UNAVAILABLE);
        } catch (ExecutionException | TimeoutException | org.springframework.kafka.KafkaException
                 | org.apache.kafka.common.KafkaException ex) {
            throw new BusinessException(ErrorCode.REACTION_UNAVAILABLE);
        }
    }
}
