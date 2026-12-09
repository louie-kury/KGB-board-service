package com.louiekury.board.post.adapter.in.kafka;

import com.louiekury.board.post.application.port.in.command.RegisterMemberNicknameUseCase;
import com.louiekury.board.post.application.port.in.command.UpdateMemberNicknameUseCase;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class MemberNicknameKafkaListener {

    private final JsonMapper jsonMapper;
    private final RegisterMemberNicknameUseCase registerMemberNicknameUseCase;
    private final UpdateMemberNicknameUseCase updateMemberNicknameUseCase;

    public MemberNicknameKafkaListener(JsonMapper jsonMapper, RegisterMemberNicknameUseCase registerMemberNicknameUseCase,
                                      UpdateMemberNicknameUseCase updateMemberNicknameUseCase) {
        this.jsonMapper = jsonMapper;
        this.registerMemberNicknameUseCase = registerMemberNicknameUseCase;
        this.updateMemberNicknameUseCase = updateMemberNicknameUseCase;
    }

    @KafkaListener(topics = "identity.member.nickname.v1", groupId = "board-member-nickname")
    public void handleMemberNickname(String message) {
        MemberNicknameEvent memberNicknameEvent = jsonMapper.readValue(message, MemberNicknameEvent.class);
        String nickname = memberNicknameEvent.getNickname();
        int nicknameVersion = memberNicknameEvent.getNicknameVersion();

        if (memberNicknameEvent.getMemberUuid() == null
                || nickname == null
                || nickname.isBlank()
                || nickname.codePointCount(0, nickname.length()) > 50) {
            throw new IllegalArgumentException("닉네임 이벤트의 회원 UUID 또는 닉네임이 유효하지 않습니다.");
        }

        String memberUuid = memberNicknameEvent.getMemberUuid().toString();
        if (nicknameVersion == 1) {
            registerMemberNicknameUseCase.registerMemberNickname(memberUuid, nickname);
        } else if (nicknameVersion > 1) {
            updateMemberNicknameUseCase.updateMemberNickname(memberUuid, nickname);
        } else {
            throw new IllegalArgumentException("닉네임 이벤트 버전은 1 이상이어야 합니다.");
        }
    }

}
