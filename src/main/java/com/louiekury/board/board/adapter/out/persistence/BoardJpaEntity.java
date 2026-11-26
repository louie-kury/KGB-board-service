package com.louiekury.board.board.adapter.out.persistence;


import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
@Getter
@Entity
@Table(name = "board", uniqueConstraints = {
    @UniqueConstraint(name = "uk_board_uuid", columnNames = "uuid"),
    @UniqueConstraint(name = "uk_board_name", columnNames = "name")
})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BoardJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "char(36)")
    private String uuid;

    @Column(nullable = false, length = 100)
    private String name;

    BoardJpaEntity(String uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    void rename(String name) {
        this.name = name;
    }
}
