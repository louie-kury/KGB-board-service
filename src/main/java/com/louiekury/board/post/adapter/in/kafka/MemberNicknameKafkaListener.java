package com.louiekury.board.post.adapter.in.kafka;

import com.louiekury.board.post.application.port.in.command.ApplyMemberNicknameEventUseCase;
import com.louiekury.board.post.application.port.in.dto.MemberProfileSnapshotDto;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class MemberNicknameKafkaListener {
    private final JsonMapper jsonMapper;
    private final ApplyMemberNicknameEventUseCase applyMemberNicknameEventUseCase;

    // 새 그룹에서 기존 닉네임 소비자가 생략했던 사진 ID까지 보관 중인 이벤트로 채운다.
    @KafkaListener(topics = "member.profile.v1", groupId = "board-member-profile-v1")
    public void handleMemberNickname(String message) {
        if (message == null) {
            return;
        }
        MemberNicknameEvent memberNicknameEvent = jsonMapper.readValue(message, MemberNicknameEvent.class);
        String eventType = memberNicknameEvent.getEventType();
        boolean withdrawn = "member.profile.withdrawn".equals(eventType);
        if (!withdrawn && !"member.profile.created".equals(eventType) && !"member.profile.updated".equals(eventType)) {
            return;
        }
        MemberNicknameEvent.Payload payload = memberNicknameEvent.getPayload();
        String nickname = withdrawn || payload == null ? null : payload.getNickname();
        if (memberNicknameEvent.getEventId() == null || memberNicknameEvent.getAggregateUuid() == null
                || memberNicknameEvent.getOccurredAt() == null
                || (!withdrawn && (nickname == null || nickname.isBlank()
                        || nickname.codePointCount(0, nickname.length()) > 50))) {
            throw new IllegalArgumentException("이벤트 ID, 회원 UUID, 발생 시각 또는 닉네임이 유효하지 않습니다.");
        }
        applyMemberNicknameEventUseCase.apply(new MemberProfileSnapshotDto(
                memberNicknameEvent.getEventId(), memberNicknameEvent.getAggregateUuid(),
                memberNicknameEvent.getOccurredAt(), nickname, withdrawn ? null : payload.getProfileMediaId(), withdrawn));
    }
}
