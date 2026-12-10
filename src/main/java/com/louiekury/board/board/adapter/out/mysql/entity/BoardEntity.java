package com.louiekury.board.board.adapter.out.mysql.entity;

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
@Table(name = "board")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BoardEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Getter(AccessLevel.NONE)
    private Long id;

    @Column(name = "uuid", nullable = false, updatable = false, length = 36, columnDefinition = "CHAR(36)")
    private String uuid;

    @Column(nullable = false, length = 100)
    private String name;

    public BoardEntity(String uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public void updateName(String name) {
        this.name = name;
    }
}
