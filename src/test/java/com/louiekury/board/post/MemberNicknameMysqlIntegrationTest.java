package com.louiekury.board.post;

import com.louiekury.board.post.adapter.in.kafka.MemberNicknameKafkaListener;
import com.louiekury.board.post.adapter.out.mysql.entity.MemberNicknameEntity;
import com.louiekury.board.post.adapter.out.mysql.repository.MemberNicknameRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.sql.SQLException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=${BOARD_TEST_MYSQL_URL}",
        "spring.datasource.username=${BOARD_TEST_MYSQL_USER}",
        "spring.datasource.password=${BOARD_TEST_MYSQL_PASSWORD}",
        "spring.datasource.hikari.connection-init-sql=SET SESSION innodb_lock_wait_timeout=1"
})
@EnabledIfEnvironmentVariable(named = "BOARD_TEST_MYSQL_URL", matches = "jdbc:mysql:.*")
class MemberNicknameMysqlIntegrationTest {
    @Autowired private EntityManager entityManager;
    @Autowired private TransactionTemplate transactionTemplate;
    @Autowired private MemberNicknameRepository memberNicknameRepository;
    @Autowired private MemberNicknameKafkaListener memberNicknameKafkaListener;

    @Test
    void savesPhotoAndIgnoresOlderUpdatesAfterReloadingFromMysql() {
        String memberUuid = UUID.randomUUID().toString();
        String profileMediaId = UUID.randomUUID().toString();
        String snapshot = """
                {"eventId":"%s","eventType":"member.profile.updated","aggregateUuid":"%s",
                 "occurredAt":"2026-12-10T04:40:19.%sZ","payload":{"nickname":"쿠리","profileMediaId":%s}}
                """;
        memberNicknameKafkaListener.handleMemberNickname(snapshot.formatted(
                UUID.randomUUID(), memberUuid, "530", "\"" + profileMediaId + "\""));
        memberNicknameKafkaListener.handleMemberNickname(snapshot.formatted(
                UUID.randomUUID(), memberUuid, "529", "null"));
        assertThat(memberNicknameRepository.findById(memberUuid).orElseThrow().getProfileMediaId())
                .isEqualTo(profileMediaId);
        memberNicknameKafkaListener.handleMemberNickname(snapshot.formatted(
                UUID.randomUUID(), memberUuid, "531", "null"));
        assertThat(memberNicknameRepository.findById(memberUuid).orElseThrow().getProfileMediaId()).isNull();
    }

    @Test
    void nicknameWriteTimeoutRollsBackReceiptAndAllowsSameEventToBeRetried() {
        String memberUuid = UUID.randomUUID().toString();
        String eventId = UUID.randomUUID().toString();
        String message = """
                {"eventId":"%s","eventType":"member.profile.updated","aggregateUuid":"%s",
                 "occurredAt":"2026-12-10T04:40:19Z","payload":{"nickname":"after",
                 "statusMessage":"private","profileImageUrl":"image"}}
                """.formatted(eventId, memberUuid);
        memberNicknameRepository.save(new MemberNicknameEntity(memberUuid, "before"));

        transactionTemplate.executeWithoutResult(status -> {
            entityManager.find(MemberNicknameEntity.class, memberUuid, LockModeType.PESSIMISTIC_WRITE);
            Throwable failure = CompletableFuture.supplyAsync(() ->
                    catchThrowable(() -> memberNicknameKafkaListener.handleMemberNickname(message)))
                    .orTimeout(15, TimeUnit.SECONDS).join();
            assertThat(failure).hasRootCauseInstanceOf(SQLException.class);
            Throwable cause = failure;
            while (cause.getCause() != null) {
                cause = cause.getCause();
            }
            assertThat(((SQLException) cause).getErrorCode()).isEqualTo(1205);
        });

        assertThat(receipts(eventId)).isZero();
        assertThat(nickname(memberUuid)).isEqualTo("before");
        memberNicknameKafkaListener.handleMemberNickname(message);
        assertThat(nickname(memberUuid)).isEqualTo("after");
        memberNicknameKafkaListener.handleMemberNickname(message);
        assertThat(receipts(eventId)).isOne();
        assertThat(entityManager.createNativeQuery("""
                select count(*) from outbox where event_id = :id and published_at is not null
                and json_type(payload) = 'OBJECT' and json_length(payload) = 0
                """, Long.class).setParameter("id", eventId).getSingleResult()).isEqualTo(1L);
    }

    private long receipts(String eventId) {
        return (Long) entityManager.createNativeQuery("select count(*) from outbox where event_id = :id", Long.class)
                .setParameter("id", eventId).getSingleResult();
    }

    private String nickname(String memberUuid) {
        return memberNicknameRepository.findById(memberUuid).orElseThrow().getNickname();
    }
}
