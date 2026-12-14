package com.louiekury.board.post.application.port.in.command;

import com.louiekury.board.post.application.port.in.dto.MemberProfileSnapshotDto;

public interface ApplyMemberNicknameEventUseCase {
    void apply(MemberProfileSnapshotDto memberProfileSnapshotDto);
}
