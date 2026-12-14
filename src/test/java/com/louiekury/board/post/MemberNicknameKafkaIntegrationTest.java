package com.louiekury.board.post;

import com.louiekury.board.post.adapter.in.kafka.MemberNicknameKafkaListener;
import com.louiekury.board.post.adapter.out.mysql.entity.MemberNicknameEntity;
import com.louiekury.board.post.adapter.out.mysql.repository.MemberNicknameRepository;
import com.louiekury.board.post.application.port.in.command.UpdateMemberNicknameUseCase;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:member_nickname;MODE=MySQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.kafka.listener.auto-startup=true"
})
@EmbeddedKafka(partitions = 1, topics = MemberNicknameKafkaIntegrationTest.TOPIC)
@Sql(statements = """
        create table if not exists outbox (
            id bigint auto_increment primary key, event_id char(36) not null unique,
            event_type varchar(100) not null, aggregate_uuid char(36) not null, payload json not null,
            occurred_at datetime(6) not null, published_at datetime(6));
        """)
@DirtiesContext
class MemberNicknameKafkaIntegrationTest {
    static final String TOPIC = "member.profile.v1";

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private MemberNicknameRepository memberNicknameRepository;

    @Autowired
    private UpdateMemberNicknameUseCase updateMemberNicknameUseCase;

    @Autowired
    private MemberNicknameKafkaListener memberNicknameKafkaListener;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private EntityManager entityManager;

    @Test
    void rejectsNicknameEventWithoutMemberUuid() {
        assertThatThrownBy(() -> memberNicknameKafkaListener.handleMemberNickname("""
                {"eventType":"member.profile.created","payload":{"nickname":"루이"}}
                """)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("회원 UUID");
    }

    @Test
    void savesSignupAndUpdatesOnlyTheMatchingMembersNickname() throws Exception {
        String memberUuid = UUID.randomUUID().toString();
        String existingMemberUuid = UUID.randomUUID().toString();
        memberNicknameRepository.save(new MemberNicknameEntity(existingMemberUuid, "기존값"));

        String created = event("created", memberUuid, "루이");
        String updated = event("updated", memberUuid, "새이름");
        send(memberUuid, created);
        awaitNickname(memberUuid, "루이");
        send(memberUuid, updated);
        awaitNickname(memberUuid, "새이름");
        send(memberUuid, event("updated", memberUuid, "최종값"));
        send(memberUuid, created);
        send(memberUuid, updated);
        send(memberUuid, """
                {"eventType":"member.profile.unknown","payload":{}}
                """);
        // The marker is on the same partition, so all preceding deliveries have finished.
        send(existingMemberUuid, event("updated", existingMemberUuid, "민호"));
        awaitNickname(existingMemberUuid, "민호");
        assertThat(memberNicknameRepository.findById(memberUuid))
                .map(MemberNicknameEntity::getNickname).contains("최종값");
    }

    @Test
    void backfillsPhotoForOldReceiptAndHandlesReplacementDeletionAndWithdrawal() throws Exception {
        String memberUuid = UUID.randomUUID().toString();
        String markerUuid = UUID.randomUUID().toString();
        String eventId = UUID.randomUUID().toString();
        String firstMediaId = UUID.randomUUID().toString();
        String nextMediaId = UUID.randomUUID().toString();
        memberNicknameRepository.save(new MemberNicknameEntity(memberUuid, "현재닉네임"));
        transactionTemplate.executeWithoutResult(transactionStatus -> entityManager.createNativeQuery("""
                insert into outbox(event_id, event_type, aggregate_uuid, payload, occurred_at, published_at)
                values (:id, 'board.member.nickname.consumed', :member, JSON_OBJECT(), current_timestamp, current_timestamp)
                """).setParameter("id", eventId).setParameter("member", memberUuid).executeUpdate());

        String firstEvent = snapshot(eventId, memberUuid, "루이", firstMediaId, 1);
        send(memberUuid, firstEvent);
        awaitPhoto(memberUuid, firstMediaId);
        awaitNickname(memberUuid, "현재닉네임");
        send(memberUuid, snapshot(UUID.randomUUID().toString(), memberUuid, "쿠리", nextMediaId, 3));
        send(memberUuid, snapshot(UUID.randomUUID().toString(), memberUuid, "과거", firstMediaId, 2));
        send(memberUuid, firstEvent);
        send(markerUuid, event("created", markerUuid, "교체완료"));
        awaitNickname(markerUuid, "교체완료");
        awaitPhoto(memberUuid, nextMediaId);
        awaitNickname(memberUuid, "쿠리");

        send(memberUuid, snapshot(UUID.randomUUID().toString(), memberUuid, "쿠리", null, 4));
        awaitPhoto(memberUuid, null);
        send(memberUuid, """
                {"eventId":"%s","eventType":"member.profile.withdrawn","aggregateUuid":"%s",
                 "occurredAt":"2026-12-10T04:40:05Z","payload":{}}
                """.formatted(UUID.randomUUID(), memberUuid));
        send(memberUuid, snapshot(UUID.randomUUID().toString(), memberUuid, "복원금지", firstMediaId, 6));
        send(markerUuid, event("updated", markerUuid, "탈퇴완료"));
        awaitNickname(markerUuid, "탈퇴완료");
        MemberNicknameEntity memberNicknameEntity = memberNicknameRepository.findById(memberUuid).orElseThrow();
        assertThat(memberNicknameEntity.isWithdrawn()).isTrue();
        assertThat(memberNicknameEntity.getProfileMediaId()).isNull();
        assertThat(memberNicknameEntity.getNickname()).isEqualTo("알 수 없는 사용자");
    }

    private String snapshot(String eventId, String memberUuid, String nickname, String profileMediaId, int second) {
        return """
                {"eventId":"%s","eventType":"member.profile.updated","aggregateUuid":"%s",
                 "occurredAt":"2026-12-10T04:40:%02dZ","payload":{"nickname":"%s","profileMediaId":%s}}
                """.formatted(eventId, memberUuid, second, nickname,
                profileMediaId == null ? "null" : "\"" + profileMediaId + "\"");
    }

    private void awaitPhoto(String memberUuid, String profileMediaId) {
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
                assertThat(memberNicknameRepository.findById(memberUuid).orElseThrow().getProfileMediaId())
                        .isEqualTo(profileMediaId));
    }

    @Test
    void acceptsUpdateAsFirstCompactedSnapshot() throws Exception {
        String memberUuid = UUID.randomUUID().toString();
        send(memberUuid, event("updated", memberUuid, "현재값"));
        awaitNickname(memberUuid, "현재값");
    }

    private String event(String type, String memberUuid, String nickname) {
        return """
                {"eventId":"%s","eventType":"member.profile.%s","aggregateUuid":"%s",
                 "occurredAt":"2026-12-10T04:40:19.529Z",
                 "payload":{"nickname":"%s","statusMessage":"hello","profileImageUrl":null}}
                """.formatted(UUID.randomUUID(), type, memberUuid, nickname);
    }

    private void send(String key, String message) throws Exception {
        kafkaTemplate.send(TOPIC, key, message).get(10, TimeUnit.SECONDS);
    }

    private void awaitNickname(String memberUuid, String nickname) {
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(memberNicknameRepository.findById(memberUuid))
                        .map(MemberNicknameEntity::getNickname).contains(nickname));
    }

    @Test
    void updatingAnUnknownMemberFailsWithoutCreatingARow() {
        String memberUuid = UUID.randomUUID().toString();

        assertThatThrownBy(() -> updateMemberNicknameUseCase.updateMemberNickname(memberUuid, "새이름"))
                .hasMessageContaining("등록된 회원 닉네임이 없습니다.");
        assertThat(memberNicknameRepository.existsById(memberUuid)).isFalse();
    }
}
