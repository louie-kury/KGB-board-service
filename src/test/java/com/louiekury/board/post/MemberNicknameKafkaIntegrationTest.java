package com.louiekury.board.post;

import com.louiekury.board.post.adapter.in.kafka.MemberNicknameKafkaListener;
import com.louiekury.board.post.adapter.out.mysql.entity.MemberNicknameEntity;
import com.louiekury.board.post.adapter.out.mysql.repository.MemberNicknameRepository;
import com.louiekury.board.post.application.port.in.command.UpdateMemberNicknameUseCase;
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
                {"eventType":"member.profile.withdrawn","payload":{}}
                """);
        // The marker is on the same partition, so all preceding deliveries have finished.
        send(existingMemberUuid, event("updated", existingMemberUuid, "민호"));
        awaitNickname(existingMemberUuid, "민호");
        assertThat(memberNicknameRepository.findById(memberUuid))
                .map(MemberNicknameEntity::getNickname).contains("최종값");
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
