package com.louiekury.board.post.adapter.out.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;

@Getter
@Entity
@DynamicUpdate
@Table(name = "member_nickname")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MemberNicknameEntity {

    @Id
    @Column(name = "member_uuid", length = 36, columnDefinition = "CHAR(36)")
    private String memberUuid;

    @Column(nullable = false, length = 50)
    private String nickname;

    @Column(name = "profile_media_id", length = 36, columnDefinition = "CHAR(36)")
    private String profileMediaId;

    @Column(name = "profile_updated_at", columnDefinition = "DATETIME(3)")
    private Instant profileUpdatedAt;

    @Column(nullable = false)
    private boolean withdrawn;

    public MemberNicknameEntity(String memberUuid, String nickname) {
        this.memberUuid = memberUuid;
        this.nickname = nickname;
    }

    public void updateNickname(String nickname) {
        if (withdrawn) {
            return;
        }
        this.nickname = nickname;
    }

    public void applyProfile(String nickname, String profileMediaId, Instant occurredAt, boolean withdrawn) {
        if (this.withdrawn || (!withdrawn && profileUpdatedAt != null && occurredAt.isBefore(profileUpdatedAt))) {
            return;
        }
        this.nickname = withdrawn ? "알 수 없는 사용자" : nickname;
        this.profileMediaId = withdrawn ? null : profileMediaId;
        this.profileUpdatedAt = occurredAt;
        this.withdrawn = withdrawn;
    }
}
