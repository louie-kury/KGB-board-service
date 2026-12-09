package com.louiekury.board.post.application.port.in.command;

public interface UpdateMemberNicknameUseCase {

    void updateMemberNickname(String memberUuid, String nickname);
}
