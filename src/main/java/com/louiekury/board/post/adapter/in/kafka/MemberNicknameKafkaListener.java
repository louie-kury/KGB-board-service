package com.louiekury.board.post.adapter.in.kafka;

import com.louiekury.board.post.application.port.in.command.ApplyMemberNicknameEventUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class MemberNicknameKafkaListener {
    private final JsonMapper jsonMapper;
    private final ApplyMemberNicknameEventUseCase applyMemberNicknameEventUseCase;

    @KafkaListener(topics = "member.profile.v1", groupId = "board-member-nickname")
    public void handleMemberNickname(String message) {
        MemberNicknameEvent memberNicknameEvent = jsonMapper.readValue(message, MemberNicknameEvent.class);
        String eventType = memberNicknameEvent.getEventType();
        if (!"member.profile.created".equals(eventType) && !"member.profile.updated".equals(eventType)) {
            return;
        }
        String nickname = memberNicknameEvent.getPayload() == null ? null : memberNicknameEvent.getPayload().getNickname();
        if (memberNicknameEvent.getEventId() == null || memberNicknameEvent.getAggregateUuid() == null
                || nickname == null || nickname.isBlank() || nickname.codePointCount(0, nickname.length()) > 50) {
            throw new IllegalArgumentException("이벤트 ID, 회원 UUID 또는 닉네임이 유효하지 않습니다.");
        }
        applyMemberNicknameEventUseCase.apply(memberNicknameEvent.getEventId().toString(),
                memberNicknameEvent.getAggregateUuid().toString(), nickname);
    }
}
