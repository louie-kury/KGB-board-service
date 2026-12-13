package com.louiekury.board.category.adapter.out.mysql.entity;

import com.louiekury.board.category.adapter.out.mysql.CategoryUuidConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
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
@Table(name = "category", uniqueConstraints = {
        @UniqueConstraint(name = "uk_category_uuid", columnNames = "uuid"),
        @UniqueConstraint(name = "uk_category_name", columnNames = "name")
})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CategoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "uuid", nullable = false, updatable = false, length = 36, columnDefinition = "CHAR(36)")
    @Convert(converter = CategoryUuidConverter.class)
    private String uuid;

    @Column(nullable = false, length = 100)
    private String name;

    public CategoryEntity(String uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public void updateName(String name) {
        this.name = name;
    }
}
