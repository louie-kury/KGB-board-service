package com.louiekury.board.reaction.adapter.in.messaging;

import com.louiekury.board.reaction.adapter.messaging.ReactionMessage;
import com.louiekury.board.reaction.application.applyreactionbatch.ApplyReactionBatchUseCase;
import com.louiekury.board.reaction.application.model.ReactionCommand;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class ReactionBatchConsumer {
    private final ObjectMapper json;
    private final ApplyReactionBatchUseCase reactions;

    private final DeadLetterPublishingRecoverer recoverer;

    @KafkaListener(id="reaction-batch", groupId="${board.reactions.group:kgb-board-reactions-v1}",
        topics="${board.reactions.topic:kgb-board.reactions.v1}", batch="true")
    public void consume(List<ConsumerRecord<String, String>> records) {
        List<ReactionCommand> commands = new ArrayList<>(records.size());
        for (ConsumerRecord<String, String> record : records) {
            try {
                ReactionMessage message = record.value() == null ? null : json.readValue(record.value(), ReactionMessage.class);
                if (message == null || !message.isValid()) {
                    throw new IllegalArgumentException("Invalid reaction payload");
                }
                ReactionCommand command = message.toCommand();
                if (!command.key().equals(record.key())) {
                    throw new IllegalArgumentException("Unexpected reaction key");
                }
                commands.add(command);
            } catch (JacksonException | IllegalArgumentException invalid) {
                // 격리 토픽 발행에 실패하면 예외를 전파해 원본 배치를 재시도한다.
                recoverer.accept(record, invalid);
            }
        }
        if (!commands.isEmpty()) {
            reactions.apply(commands);
        }
    }
}
