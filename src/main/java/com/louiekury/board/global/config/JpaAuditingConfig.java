package com.louiekury.board.global.config;

import com.louiekury.board.global.persistence.BaseEntity;
import java.util.Optional;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@Configuration
@EnableJpaAuditing(modifyOnCreate = false, dateTimeProviderRef = "utcDateTimeProvider")
class JpaAuditingConfig {
    @Bean
    DateTimeProvider utcDateTimeProvider() {
        return () -> Optional.of(BaseEntity.utcNow());
    }
}
