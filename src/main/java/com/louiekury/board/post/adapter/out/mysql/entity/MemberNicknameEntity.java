package com.louiekury.board.post.adapter.out.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "member_nickname")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MemberNicknameEntity {

    @Id
    @Column(name = "member_uuid", length = 36, columnDefinition = "CHAR(36)")
    private String memberUuid;

    @Column(nullable = false, length = 50)
    private String nickname;

    public MemberNicknameEntity(String memberUuid, String nickname) {
        this.memberUuid = memberUuid;
        this.nickname = nickname;
    }

    public void updateNickname(String nickname) {
        this.nickname = nickname;
    }
}
