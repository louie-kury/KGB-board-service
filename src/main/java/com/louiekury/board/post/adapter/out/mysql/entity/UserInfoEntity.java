package com.louiekury.board.post.adapter.out.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "user_info")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserInfoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nickname;

    @Column(name = "user_uuid", nullable = false, length = 36)
    private String userUuid;

    @Column(nullable = false, length = 20)
    private String type;

    public UserInfoEntity(String nickname, String userUuid, String type) {
        this.nickname = nickname;
        this.userUuid = userUuid;
        this.type = type;
    }
}
