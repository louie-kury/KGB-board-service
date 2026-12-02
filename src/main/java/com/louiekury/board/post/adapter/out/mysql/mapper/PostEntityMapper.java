package com.louiekury.board.post.adapter.out.mysql.mapper;

import com.louiekury.board.post.adapter.out.mysql.entity.PostEntity;
import com.louiekury.board.post.domain.model.PostDomain;
import org.springframework.stereotype.Component;

@Component
public class PostEntityMapper {

    public PostEntity toPost(PostDomain post, long boardId, long categoryId) {
        return new PostEntity(post.getUuid(), boardId, categoryId,
                post.getAuthorUuid(), post.getTitle(), post.getContent(), post.getCreatedAt().toLocalDateTime());
    }
}
