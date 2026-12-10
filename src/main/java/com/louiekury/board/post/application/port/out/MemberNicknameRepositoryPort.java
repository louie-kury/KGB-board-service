package com.louiekury.board.post.application.port.out;

public interface MemberNicknameRepositoryPort {

    void save(String memberUuid, String nickname);

    void update(String memberUuid, String nickname);
}
