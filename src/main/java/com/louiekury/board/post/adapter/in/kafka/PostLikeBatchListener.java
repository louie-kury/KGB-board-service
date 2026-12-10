package com.louiekury.board.post.adapter.in.kafka;

import com.louiekury.board.post.application.port.in.command.ApplyPostLikeBatchUseCase;
import com.louiekury.board.post.application.port.in.dto.PostLikeRequestDto;
import java.util.ArrayList;
import java.util.List;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class PostLikeBatchListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(PostLikeBatchListener.class);
    private final JsonMapper jsonMapper;
    private final ApplyPostLikeBatchUseCase applyPostLikeBatchUseCase;

    public PostLikeBatchListener(JsonMapper jsonMapper, ApplyPostLikeBatchUseCase applyPostLikeBatchUseCase) {
        this.jsonMapper = jsonMapper;
        this.applyPostLikeBatchUseCase = applyPostLikeBatchUseCase;
    }

    @KafkaListener(id = "board-post-like", topics = "${board.post-like-topic}", batch = "true", ackMode = "BATCH",
            containerPostProcessor = "postLikeContainerPostProcessor")
    public void consume(List<ConsumerRecord<String, String>> consumerRecordList) {
        List<PostLikeRequestDto> postLikeRequestDtoList = new ArrayList<>(consumerRecordList.size());
        for (ConsumerRecord<String, String> consumerRecord : consumerRecordList) {
            try {
                PostLikeRequestDto postLikeRequestDto = consumerRecord.value() == null ? null
                        : jsonMapper.readValue(consumerRecord.value(), PostLikeRequestDto.class);
                if (postLikeRequestDto != null && postLikeRequestDto.getPostUuid().toString().equals(consumerRecord.key())) {
                    postLikeRequestDtoList.add(postLikeRequestDto);
                    continue;
                }
            } catch (JacksonException jacksonException) {
                // 역직렬화할 수 없는 레코드는 재처리해도 복구되지 않는다.
            }
            LOGGER.error("잘못된 게시글 좋아요 이벤트입니다. partition={}, offset={}", consumerRecord.partition(), consumerRecord.offset());
        }
        if (!postLikeRequestDtoList.isEmpty()) {
            applyPostLikeBatchUseCase.applyBatch(postLikeRequestDtoList);
        }
    }
}
