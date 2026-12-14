package com.louiekury.board.post.adapter.out.mysql;

import com.louiekury.board.post.adapter.out.mysql.entity.MemberNicknameEntity;
import com.louiekury.board.post.adapter.out.mysql.repository.MemberNicknameRepository;
import com.louiekury.board.post.application.port.out.MemberNicknameRepositoryPort;
import com.louiekury.board.post.application.port.in.command.ApplyMemberNicknameEventUseCase;
import com.louiekury.board.post.application.port.in.dto.MemberProfileSnapshotDto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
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
    public void apply(MemberProfileSnapshotDto memberProfileSnapshotDto) {
        String memberUuid = memberProfileSnapshotDto.getMemberUuid().toString();
        String eventId = memberProfileSnapshotDto.getEventId().toString();
        int inserted = entityManager.createNativeQuery(
                        """
                        insert ignore into outbox (event_id, event_type, aggregate_uuid, payload, occurred_at, published_at)
                        values (:eventId, 'board.member.profile.consumed', :memberUuid, JSON_OBJECT(),
                                current_timestamp(6), current_timestamp(6))
                        """)
                .setParameter("eventId", eventId)
                .setParameter("memberUuid", memberUuid)
                .executeUpdate();
        if (inserted == 0 && !upgradeNicknameReceipt(eventId, memberUuid)) {
            return;
        }
        MemberNicknameEntity memberNicknameEntity = entityManager.find(MemberNicknameEntity.class, memberUuid,
                LockModeType.PESSIMISTIC_WRITE);
        if (memberNicknameEntity == null) {
            memberNicknameEntity = new MemberNicknameEntity(memberUuid, memberProfileSnapshotDto.getNickname());
        }
        // 이전 소비자가 이미 반영한 닉네임을 과거 값으로 되돌리지 않는다.
        String nickname = inserted == 0 ? memberNicknameEntity.getNickname() : memberProfileSnapshotDto.getNickname();
        String profileMediaId = memberProfileSnapshotDto.getProfileMediaId() == null ? null
                : memberProfileSnapshotDto.getProfileMediaId().toString();
        memberNicknameEntity.applyProfile(nickname, profileMediaId,
                memberProfileSnapshotDto.getOccurredAt(), memberProfileSnapshotDto.isWithdrawn());
        memberNicknameRepository.save(memberNicknameEntity);
    }

    // 구 버전이 닉네임만 처리한 이벤트는 사진까지 한 번만 반영한다.
    private boolean upgradeNicknameReceipt(String eventId, String memberUuid) {
        return entityManager.createNativeQuery("""
                        update outbox set event_type = 'board.member.profile.consumed'
                        where event_id = :eventId and aggregate_uuid = :memberUuid
                          and event_type = 'board.member.nickname.consumed' and published_at is not null
                        """)
                .setParameter("eventId", eventId)
                .setParameter("memberUuid", memberUuid)
                .executeUpdate() == 1;
    }

    @Override
    @Transactional
    public void save(String memberUuid, String nickname) {
        MemberNicknameEntity memberNicknameEntity = memberNicknameRepository.findById(memberUuid).orElse(null);
        if (memberNicknameEntity == null) {
            memberNicknameRepository.save(new MemberNicknameEntity(memberUuid, nickname));
        } else {
            memberNicknameEntity.updateNickname(nickname);
        }
    }

    @Override
    @Transactional
    public void update(String memberUuid, String nickname) {
        MemberNicknameEntity memberNicknameEntity = memberNicknameRepository.findById(memberUuid)
                .orElseThrow(() -> new IllegalStateException("등록된 회원 닉네임이 없습니다."));
        memberNicknameEntity.updateNickname(nickname);
    }
}
