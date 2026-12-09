package com.louiekury.board.post.adapter.out.mysql;

import com.louiekury.board.post.adapter.out.mysql.entity.MemberNicknameEntity;
import com.louiekury.board.post.adapter.out.mysql.repository.MemberNicknameRepository;
import com.louiekury.board.post.application.port.out.MemberNicknameRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class MemberNicknameRepositoryAdapter implements MemberNicknameRepositoryPort {

    private final MemberNicknameRepository memberNicknameRepository;

    @Override
    public void save(String memberUuid, String nickname) {
        MemberNicknameEntity memberNicknameEntity = new MemberNicknameEntity(memberUuid, nickname);
        memberNicknameRepository.save(memberNicknameEntity);
    }

    @Override
    @Transactional
    public void update(String memberUuid, String nickname) {
        MemberNicknameEntity memberNicknameEntity = memberNicknameRepository.findById(memberUuid)
                .orElseThrow(() -> new IllegalStateException("등록된 회원 닉네임이 없습니다."));
        memberNicknameEntity.updateNickname(nickname);
    }
}
