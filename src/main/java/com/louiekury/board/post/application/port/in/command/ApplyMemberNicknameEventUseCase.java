package com.louiekury.board.post.application.port.in.command;

public interface ApplyMemberNicknameEventUseCase {
    void apply(String eventId, String memberUuid, String nickname);
}
