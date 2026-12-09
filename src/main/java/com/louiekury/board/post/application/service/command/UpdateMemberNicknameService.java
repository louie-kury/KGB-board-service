package com.louiekury.board.post.application.service.command;

import com.louiekury.board.post.application.port.in.command.UpdateMemberNicknameUseCase;
import com.louiekury.board.post.application.port.out.MemberNicknameRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UpdateMemberNicknameService implements UpdateMemberNicknameUseCase {

    private final MemberNicknameRepositoryPort memberNicknameRepositoryPort;

    @Override
    public void updateMemberNickname(String memberUuid, String nickname) {
        memberNicknameRepositoryPort.update(memberUuid, nickname);
    }
}
