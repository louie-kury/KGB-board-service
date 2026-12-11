package com.louiekury.board.post.adapter.out.mysql;

import com.louiekury.board.post.adapter.out.mysql.entity.MemberNicknameEntity;
import com.louiekury.board.post.adapter.out.mysql.repository.MemberNicknameRepository;
import com.louiekury.board.post.application.port.out.MemberNicknameRepositoryPort;
import com.louiekury.board.post.application.port.in.command.ApplyMemberNicknameEventUseCase;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class MemberNicknameRepositoryAdapter implements MemberNicknameRepositoryPort, ApplyMemberNicknameEventUseCase {

    private final MemberNicknameRepository memberNicknameRepository;
    private final EntityManager entityManager;

    @Override
    @Transactional
    public void apply(String eventId, String memberUuid, String nickname) {
        int inserted = entityManager.createNativeQuery(
                        """
                        insert ignore into outbox (event_id, event_type, aggregate_uuid, payload, occurred_at, published_at)
                        values (:eventId, 'board.member.nickname.consumed', :memberUuid, JSON_OBJECT(),
                                current_timestamp(6), current_timestamp(6))
                        """)
                .setParameter("eventId", eventId)
                .setParameter("memberUuid", memberUuid)
                .executeUpdate();
        if (inserted == 1) {
            // A compacted topic can deliver an update as the first snapshot for this member.
            save(memberUuid, nickname);
        }
    }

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
