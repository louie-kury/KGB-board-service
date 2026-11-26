package com.louiekury.board.post.adapter.out.persistence;

import jakarta.persistence.*;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "category")
class CategoryJpaEntity {
    @Id private Long id;
    @Column(columnDefinition = "char(36)") private String uuid;
    private String name;
}
