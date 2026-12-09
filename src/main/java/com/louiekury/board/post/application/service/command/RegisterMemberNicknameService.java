package com.louiekury.board.post.application.service.command;

import com.louiekury.board.post.application.port.in.command.RegisterMemberNicknameUseCase;
import com.louiekury.board.post.application.port.out.MemberNicknameRepositoryPort;
import org.springframework.stereotype.Service;

@Service
public class RegisterMemberNicknameService implements RegisterMemberNicknameUseCase {

    private final MemberNicknameRepositoryPort memberNicknameRepositoryPort;

    public RegisterMemberNicknameService(MemberNicknameRepositoryPort memberNicknameRepositoryPort) {
        this.memberNicknameRepositoryPort = memberNicknameRepositoryPort;
    }

    @Override
    public void registerMemberNickname(String memberUuid, String nickname) {
        memberNicknameRepositoryPort.save(memberUuid, nickname);
    }
}
