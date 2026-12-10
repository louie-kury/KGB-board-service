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
@DirtiesContext
class MemberNicknameKafkaIntegrationTest {
    static final String TOPIC = "identity.member.nickname.v1";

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
                {"nickname":"루이","nicknameVersion":1}
                """)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("회원 UUID");
    }

    @Test
    void savesSignupAndUpdatesOnlyTheMatchingMembersNickname() throws Exception {
        String memberUuid = UUID.randomUUID().toString();
        String existingMemberUuid = UUID.randomUUID().toString();
        memberNicknameRepository.save(new MemberNicknameEntity(existingMemberUuid, "기존값"));

        kafkaTemplate.send(TOPIC, existingMemberUuid, """
                {"memberUuid":"%s","nickname":"민호","nicknameVersion":1}
                """.formatted(existingMemberUuid)).get(10, TimeUnit.SECONDS);
        kafkaTemplate.send(TOPIC, memberUuid, """
                {"memberUuid":"%s","nickname":"루이"}
                """.formatted(memberUuid)).get(10, TimeUnit.SECONDS);

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(memberNicknameRepository.findById(memberUuid))
                        .map(MemberNicknameEntity::getNickname).contains("루이"));

        kafkaTemplate.send(TOPIC, memberUuid, """
                {"memberUuid":"%s","nickname":"새이름","nicknameVersion":2}
                """.formatted(memberUuid)).get(10, TimeUnit.SECONDS);
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(memberNicknameRepository.findById(memberUuid))
                        .map(MemberNicknameEntity::getNickname).contains("새이름"));
        assertThat(memberNicknameRepository.findById(existingMemberUuid))
                .map(MemberNicknameEntity::getNickname).contains("민호");
    }

    @Test
    void updatingAnUnknownMemberFailsWithoutCreatingARow() {
        String memberUuid = UUID.randomUUID().toString();

        assertThatThrownBy(() -> updateMemberNicknameUseCase.updateMemberNickname(memberUuid, "새이름"))
                .hasMessageContaining("등록된 회원 닉네임이 없습니다.");
        assertThat(memberNicknameRepository.existsById(memberUuid)).isFalse();
    }
}
