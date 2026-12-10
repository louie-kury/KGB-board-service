package com.louiekury.board.post.adapter.out.kafka;

import com.louiekury.board.post.application.port.in.dto.PostLikeRequestDto;
import com.louiekury.board.post.application.port.out.PostLikePublisherPort;
import com.louiekury.board.post.domain.exception.PostLikeUnavailableException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class PostLikePublisher implements PostLikePublisherPort {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;
    private final String topic;

    public PostLikePublisher(KafkaTemplate<String, String> kafkaTemplate, JsonMapper jsonMapper,
                             @Value("${board.post-like-topic}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.jsonMapper = jsonMapper;
        this.topic = topic;
    }

    @Override
    public void publish(PostLikeRequestDto postLikeRequestDto) {
        String message = jsonMapper.writeValueAsString(postLikeRequestDto);
        try {
            kafkaTemplate.send(topic, postLikeRequestDto.getPostUuid().toString(), message).get(5, TimeUnit.SECONDS);
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            throw new PostLikeUnavailableException(interruptedException);
        } catch (ExecutionException | TimeoutException | RuntimeException exception) {
            throw new PostLikeUnavailableException(exception);
        }
    }
}
