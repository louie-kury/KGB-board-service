package com.louiekury.board.post.adapter.in.kafka;

import java.util.UUID;
import lombok.Getter;

@Getter
public class MemberNicknameEvent {
    private UUID memberUuid;
    private String nickname;
    private int nicknameVersion = 1;
}
