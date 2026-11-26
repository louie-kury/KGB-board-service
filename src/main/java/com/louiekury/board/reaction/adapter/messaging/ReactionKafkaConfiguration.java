package com.louiekury.board.reaction.adapter.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.apache.kafka.common.TopicPartition;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
class ReactionKafkaConfiguration {
    @Bean
    NewTopic reactionTopic(@Value("${board.reactions.topic:kgb-board.reactions.v1}") String topic) {
        return TopicBuilder.name(topic).partitions(3).build();
    }

    @Bean
    NewTopic reactionDeadLetterTopic(@Value("${board.reactions.topic:kgb-board.reactions.v1}") String topic) {
        return TopicBuilder.name(topic + ".DLT").partitions(3).build();
    }

    @Bean
    DeadLetterPublishingRecoverer reactionRecoverer(KafkaTemplate<String, String> kafka) {
        var recoverer = new DeadLetterPublishingRecoverer(kafka,
            (record, error) -> new TopicPartition(record.topic() + ".DLT", -1));
        recoverer.setFailIfSendResultIsError(true);
        return recoverer;
    }

    @Bean
    DefaultErrorHandler reactionErrorHandler() {
        // A failing batch must never be acknowledged after a fixed number of retries.
        return new DefaultErrorHandler(new FixedBackOff(1000, FixedBackOff.UNLIMITED_ATTEMPTS));
    }
}
