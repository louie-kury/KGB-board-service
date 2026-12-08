package com.louiekury.board.post.adapter.out.mysql.repository;

import com.louiekury.board.post.adapter.out.mysql.entity.MemberNicknameEntity;
import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface MemberNicknameRepository extends Repository<MemberNicknameEntity, String> {
    Optional<MemberNicknameEntity> findById(String memberUuid);
}
