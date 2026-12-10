package com.louiekury.board.post.adapter.in.kafka;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ContainerPostProcessor;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration(proxyBeanMethods = false)
public class PostLikeKafkaConfig {

    @Bean
    ContainerPostProcessor<String, String, ConcurrentMessageListenerContainer<String, String>> postLikeContainerPostProcessor() {
        return (ConcurrentMessageListenerContainer<String, String> concurrentMessageListenerContainer) ->
                concurrentMessageListenerContainer.setCommonErrorHandler(
                        new DefaultErrorHandler(new FixedBackOff(1000, FixedBackOff.UNLIMITED_ATTEMPTS)));
    }
}
